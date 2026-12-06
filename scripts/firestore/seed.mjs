// Uploads app/src/main/assets/seed/*.json to Cloud Firestore so careers and quiz
// questions live in the database (and can be edited there later).
//
// Usage (the "Seed Firestore" GitHub workflow runs this):
//   FIREBASE_SERVICE_ACCOUNT='<service account JSON>' node scripts/firestore/seed.mjs [--dry-run]
//
// It mirrors the bundled files exactly: documents are overwritten, and careers or
// questions that no longer exist in the files are deleted.
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { dirname, resolve } from 'node:path';
import { cert, initializeApp } from 'firebase-admin/app';
import { FieldValue, getFirestore } from 'firebase-admin/firestore';

const root = resolve(dirname(fileURLToPath(import.meta.url)), '../..');
const seedDir = resolve(root, 'app/src/main/assets/seed');
const dryRun = process.argv.includes('--dry-run');

const careersFile = JSON.parse(readFileSync(resolve(seedDir, 'careers.json'), 'utf8'));
const questionsFile = JSON.parse(readFileSync(resolve(seedDir, 'questions.json'), 'utf8'));
const careers = careersFile.careers;
const questions = questionsFile.questions;

// Basic checks so a broken file never reaches the database.
const fail = (msg) => { console.error(`Seed data problem: ${msg}`); process.exit(1); };
if (!Array.isArray(careers) || careers.length === 0) fail('careers.json has no careers');
if (!Array.isArray(questions) || questions.length === 0) fail('questions.json has no questions');
for (const c of careers) if (!c.id || !c.title) fail(`career without id/title: ${JSON.stringify(c).slice(0, 80)}`);
for (const q of questions) if (!q.id || !q.text || !Array.isArray(q.options) || q.options.length < 2) fail(`bad question ${q.id}`);
if (new Set(careers.map((c) => c.id)).size !== careers.length) fail('duplicate career ids');
if (new Set(questions.map((q) => q.id)).size !== questions.length) fail('duplicate question ids');

console.log(`Prepared ${careers.length} careers and ${questions.length} questions.`);
if (dryRun) {
  console.log('Dry run: nothing was written.');
  process.exit(0);
}

const raw = process.env.FIREBASE_SERVICE_ACCOUNT;
if (!raw) fail('FIREBASE_SERVICE_ACCOUNT is not set. Add it as a GitHub Actions secret.');
let serviceAccount;
try {
  serviceAccount = JSON.parse(raw);
} catch {
  fail('FIREBASE_SERVICE_ACCOUNT is not valid JSON. Paste the whole key file contents into the secret.');
}

initializeApp({ credential: cert(serviceAccount) });
const db = getFirestore();
console.log(`Writing to project: ${serviceAccount.project_id}`);

async function mirror(collectionName, items, toDoc) {
  const col = db.collection(collectionName);
  const wanted = new Set(items.map((i) => i.id));
  const existing = await col.listDocuments();
  const batch = db.batch();
  items.forEach((item, index) => batch.set(col.doc(item.id), toDoc(item, index)));
  const stale = existing.filter((ref) => !wanted.has(ref.id));
  stale.forEach((ref) => batch.delete(ref));
  await batch.commit();
  console.log(`${collectionName}: wrote ${items.length}, deleted ${stale.length} stale`);
}

await mirror('careers', careers, (c) => ({ ...c }));
// "order" keeps questions in the same sequence as the file.
await mirror('quizQuestions', questions, (q, index) => ({ ...q, order: index + 1 }));
await db.doc('meta/content').set({
  careersVersion: careersFile.version ?? 1,
  questionsVersion: questionsFile.version ?? 1,
  careersCount: careers.length,
  questionsCount: questions.length,
  updatedAt: FieldValue.serverTimestamp(),
});
console.log('Done. Open the app, then Profile > App diagnostics: career data should say "Cloud Firestore".');
