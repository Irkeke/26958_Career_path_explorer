// Security rules tests for firestore.rules.
// Run from the repository root (CI does this):
//   firestore-tests/node_modules/.bin/firebase emulators:exec --only firestore \
//     --project demo-career-path "node --test firestore-tests/rules.test.mjs"
import { readFileSync } from 'node:fs';
import { after, before, beforeEach, describe, test } from 'node:test';
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from '@firebase/rules-unit-testing';
import {
  collection,
  deleteDoc,
  doc,
  getDoc,
  getDocs,
  serverTimestamp,
  setDoc,
  updateDoc,
} from 'firebase/firestore';

let env;

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-career-path',
    firestore: { rules: readFileSync('firestore.rules', 'utf8') },
  });
});

after(async () => {
  await env?.cleanup();
});

beforeEach(async () => {
  await env.clearFirestore();
});

const alice = () => env.authenticatedContext('alice').firestore();
const bob = () => env.authenticatedContext('bob').firestore();
const guest = () => env.unauthenticatedContext().firestore();

const profile = (uid, extra = {}) => ({
  userId: uid,
  fullName: 'Alice Uwase',
  email: 'alice@example.com',
  createdAt: serverTimestamp(),
  ...extra,
});

const quizResult = (extra = {}) => ({
  answers: { q01: 'q01a', q02: 'q02b' },
  topMatches: [{ careerId: 'software-developer', percent: 92 }],
  strengths: ['TECHNICAL'],
  answeredCount: 20,
  totalQuestions: 20,
  completedAtMillis: 1700000000000,
  completedAt: serverTimestamp(),
  algorithmVersion: 1,
  ...extra,
});

/** Writes data with rules disabled, to set up a starting state. */
const seed = (path, data) =>
  env.withSecurityRulesDisabled((ctx) => setDoc(doc(ctx.firestore(), path), data));

describe('user profiles', () => {
  test('a student can create and read their own profile', async () => {
    await assertSucceeds(setDoc(doc(alice(), 'users/alice'), profile('alice')));
    await assertSucceeds(getDoc(doc(alice(), 'users/alice')));
  });

  test('nobody else can read a profile', async () => {
    await seed('users/alice', { userId: 'alice', fullName: 'A', email: 'a@x.com', createdAt: new Date() });
    await assertFails(getDoc(doc(bob(), 'users/alice')));
    await assertFails(getDoc(doc(guest(), 'users/alice')));
  });

  test('cannot create a profile for someone else', async () => {
    await assertFails(setDoc(doc(alice(), 'users/bob'), profile('bob')));
  });

  test('rejects unknown fields, empty names and a mismatched userId', async () => {
    await assertFails(setDoc(doc(alice(), 'users/alice'), profile('alice', { role: 'admin' })));
    await assertFails(setDoc(doc(alice(), 'users/alice'), profile('alice', { fullName: '' })));
    await assertFails(setDoc(doc(alice(), 'users/alice'), profile('bob')));
  });

  test('createdAt must be the server time', async () => {
    await assertFails(setDoc(doc(alice(), 'users/alice'), profile('alice', { createdAt: new Date(2000, 0, 1) })));
  });

  test('can record a login but cannot change userId or createdAt', async () => {
    await assertSucceeds(setDoc(doc(alice(), 'users/alice'), profile('alice')));
    await assertSucceeds(updateDoc(doc(alice(), 'users/alice'), { lastLoginAt: serverTimestamp() }));
    await assertFails(updateDoc(doc(alice(), 'users/alice'), { userId: 'mallory' }));
    await assertFails(updateDoc(doc(alice(), 'users/alice'), { createdAt: new Date(2000, 0, 1) }));
  });

  test('profiles cannot be deleted from the app', async () => {
    await assertSucceeds(setDoc(doc(alice(), 'users/alice'), profile('alice')));
    await assertFails(deleteDoc(doc(alice(), 'users/alice')));
  });
});

describe('favourites', () => {
  const fav = (careerId) => ({ careerId, createdAt: serverTimestamp() });

  test('a student can add, read and remove their own favourite', async () => {
    const ref = doc(alice(), 'users/alice/favourites/nurse');
    await assertSucceeds(setDoc(ref, fav('nurse')));
    await assertSucceeds(getDoc(ref));
    await assertSucceeds(deleteDoc(ref));
  });

  test('the document id must equal the careerId', async () => {
    await assertFails(setDoc(doc(alice(), 'users/alice/favourites/nurse'), fav('accountant')));
  });

  test('extra fields are rejected', async () => {
    await assertFails(setDoc(doc(alice(), 'users/alice/favourites/nurse'), { ...fav('nurse'), note: 'x' }));
  });

  test('another student cannot read or write my favourites', async () => {
    await seed('users/alice/favourites/nurse', { careerId: 'nurse', createdAt: new Date() });
    await assertFails(getDoc(doc(bob(), 'users/alice/favourites/nurse')));
    await assertFails(setDoc(doc(bob(), 'users/alice/favourites/agronomist'), fav('agronomist')));
    await assertFails(deleteDoc(doc(bob(), 'users/alice/favourites/nurse')));
  });
});

describe('quiz results', () => {
  test('a student can save and read their own result', async () => {
    const ref = doc(alice(), 'users/alice/quizResults/r1');
    await assertSucceeds(setDoc(ref, quizResult()));
    await assertSucceeds(getDoc(ref));
  });

  test('results are append-only', async () => {
    const ref = doc(alice(), 'users/alice/quizResults/r1');
    await assertSucceeds(setDoc(ref, quizResult()));
    await assertFails(updateDoc(ref, { answeredCount: 1 }));
    await assertFails(deleteDoc(ref));
  });

  test('invalid results are rejected', async () => {
    const ref = doc(alice(), 'users/alice/quizResults/r2');
    await assertFails(setDoc(ref, quizResult({ answeredCount: 25 })));
    await assertFails(setDoc(ref, quizResult({ answers: {} })));
    await assertFails(setDoc(ref, quizResult({ score: 100 })));
    await assertFails(setDoc(ref, quizResult({ completedAt: new Date(2000, 0, 1) })));
  });

  test('another student cannot read my results', async () => {
    await seed('users/alice/quizResults/r1', { answers: { q01: 'q01a' } });
    await assertFails(getDoc(doc(bob(), 'users/alice/quizResults/r1')));
  });
});

describe('assistant chat history', () => {
  const message = (extra = {}) => ({
    role: 'user',
    text: 'What does a nurse do?',
    createdAtMillis: 1700000000000,
    createdAt: serverTimestamp(),
    ...extra,
  });
  const path = 'users/alice/chats/main/messages/m1';

  test('a student can save, read and delete their own messages', async () => {
    await assertSucceeds(setDoc(doc(alice(), path), message()));
    await assertSucceeds(setDoc(doc(alice(), 'users/alice/chats/main/messages/m2'), message({ role: 'assistant', text: 'Nurses care for patients.' })));
    await assertSucceeds(getDoc(doc(alice(), path)));
    await assertSucceeds(deleteDoc(doc(alice(), path)));
  });

  test('messages cannot be edited after saving', async () => {
    await assertSucceeds(setDoc(doc(alice(), path), message()));
    await assertFails(updateDoc(doc(alice(), path), { text: 'changed' }));
  });

  test('invalid messages are rejected', async () => {
    await assertFails(setDoc(doc(alice(), path), message({ role: 'system' })));
    await assertFails(setDoc(doc(alice(), path), message({ text: '' })));
    await assertFails(setDoc(doc(alice(), path), message({ text: 'x'.repeat(4001) })));
    await assertFails(setDoc(doc(alice(), path), message({ extra: true })));
  });

  test('another student cannot read or write my chat', async () => {
    await seed(path, { role: 'user', text: 'hi', createdAtMillis: 1, createdAt: new Date() });
    await assertFails(getDoc(doc(bob(), path)));
    await assertFails(setDoc(doc(bob(), 'users/alice/chats/main/messages/m9'), message()));
    await assertFails(getDocs(collection(guest(), 'users/alice/chats/main/messages')));
  });
});

describe('shared career data', () => {
  test('anyone can read careers and questions', async () => {
    await seed('careers/nurse', { title: 'Registered Nurse' });
    await seed('quizQuestions/q01', { text: 'Question', order: 1 });
    await assertSucceeds(getDoc(doc(guest(), 'careers/nurse')));
    await assertSucceeds(getDoc(doc(alice(), 'quizQuestions/q01')));
  });

  test('nobody can change careers or questions from the app', async () => {
    await assertFails(setDoc(doc(alice(), 'careers/fake'), { title: 'Fake career' }));
    await assertFails(setDoc(doc(guest(), 'quizQuestions/q99'), { text: 'Injected' }));
    await assertFails(setDoc(doc(alice(), 'meta/content'), { careersVersion: 99 }));
  });

  test('unknown collections are denied', async () => {
    await assertFails(setDoc(doc(alice(), 'admin/settings'), { open: true }));
    await assertFails(getDoc(doc(alice(), 'admin/settings')));
  });

  test('nobody can list all users, signed in or not', async () => {
    await seed('users/alice', { userId: 'alice', fullName: 'A', email: 'a@x.com', createdAt: new Date() });
    await assertFails(getDocs(collection(guest(), 'users')));
    await assertFails(getDocs(collection(bob(), 'users')));
  });
});
