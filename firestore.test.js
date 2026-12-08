const { test, before, after, beforeEach } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require('@firebase/rules-unit-testing');

const DATABASE_ID = 'ai-studio-android-obitury-a1560df8-2830-4d91-aefd-b1480dbad479';
const PROJECT_ID = 'demo-obitury-rules-test';
const ADMIN_EMAIL = 'rakesh.handoo088@gmail.com';

let testEnv;

function validUnpaidProfile(uid, extra = {}) {
  const now = new Date();
  return {
    userId: uid,
    phoneNumber: '+919876543210',
    email: '',
    displayName: 'Rakesh Sharma',
    authMethod: 'CAPTCHA_GOOGLE',
    paymentStatus: 'UNPAID',
    amountPaidInr: 0,
    paidViaApp: '',
    upiTransactionRef: '',
    payeeNumber: '9797455459',
    createdAt: now,
    updatedAt: now,
    ...extra,
  };
}

function validPaidUpdate(existing, extra = {}) {
  const now = new Date();
  return {
    ...existing,
    paymentStatus: 'PAID',
    amountPaidInr: 100,
    paidViaApp: 'Google Pay',
    upiTransactionRef: '434219876543',
    payeeNumber: '9797455459',
    updatedAt: now,
    paidAt: now,
    ...extra,
  };
}

function validPaymentRecord(uid, extra = {}) {
  return {
    userId: uid,
    amountInr: 100,
    currency: 'INR',
    payeeNumber: '9797455459',
    payeeVpa: '9797455459@upi',
    upiApp: 'Google Pay',
    transactionRef: '434219876543',
    verificationMethod: 'UPI_INTENT_CALLBACK',
    status: 'PAID',
    payerPhone: '+919876543210',
    createdAt: new Date(),
    ...extra,
  };
}

function validAppConfig(extra = {}) {
  return {
    announcementTitle: 'Community Notice',
    announcementMessage: 'Obitury is free for everyone to share memorial notices.',
    announcementActive: true,
    latestVersionName: '1.1',
    latestVersionCode: 2,
    updateNotes: 'Public community board and admin updates added.',
    playStoreUrl: 'https://play.google.com/store/apps/details?id=com.aistudio.obitury.mkrpvn',
    supportMessage: 'Community Support',
    gpayUpiId: 'rakeshhandoo@okaxis',
    gpayQrPayload: 'upi://pay?pa=rakeshhandoo@okaxis&pn=Vasnubawans%20Asnas%20Jay&am=100.00&cu=INR',
    updatedByEmail: ADMIN_EMAIL,
    updatedAt: new Date(),
    ...extra,
  };
}

function validPublicNotice(authorUid, extra = {}) {
  const now = new Date();
  return {
    authorUid,
    authorName: 'Rajesh Kaul',
    category: 'OBITUARY',
    language: 'ENGLISH',
    deceasedName: 'Late Shri Mohan Lal Kaul',
    heading: 'OBITUARY',
    bodyText: 'With profound grief and sorrow, we inform the sad demise of Late Shri Mohan Lal Kaul.',
    ceremonySummary: 'Tenth-Day Kriya on 15 December 2026 at 10:00 AM',
    cityOrArea: 'Roop Nagar, Jammu',
    contactNumbers: '9419100001',
    mapsUrl: 'https://www.google.com/maps/dir/?api=1&destination=32.7580,74.8250',
    pinned: false,
    createdAt: now,
    updatedAt: now,
    ...extra,
  };
}

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      databaseId: DATABASE_ID,
      host: '127.0.0.1',
      port: 8085,
      rules: fs.readFileSync('firestore.rules', 'utf8'),
    },
  });
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

after(async () => {
  await testEnv.cleanup();
});

test('unauthenticated client cannot read/write private users or tamper with public schema, but can use login-free public daily pages', async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  // Private user profiles remain strictly blocked
  await assertFails(unauthDb.doc('users/user-1').get());
  await assertFails(unauthDb.doc('users/user-1').set(validUnpaidProfile('user-1')));
  // Admin config writes remain blocked, public read allowed
  await assertFails(unauthDb.doc('appConfig/global').set(validAppConfig()));
  await assertSucceeds(unauthDb.doc('appConfig/global').get());
  // Login-free Public Daily Pages: reading & valid guest publish succeed, forged UID or pinning rejected
  await assertSucceeds(unauthDb.collection('publicNotices').get());
  await assertFails(unauthDb.doc('publicNotices/n-forge').set(validPublicNotice('user-1')));
  await assertFails(unauthDb.doc('publicNotices/n-pin').set(validPublicNotice('guest_device123456', { pinned: true })));
  await assertSucceeds(unauthDb.doc('publicNotices/n-guest').set(validPublicNotice('guest_device123456', { category: 'TENTH_DAY_KRIYE', photoBase64: 'dGVzdA==' })));
  await assertFails(unauthDb.doc('publicNotices/n-bigphoto').set(validPublicNotice('guest_device123456', { photoBase64: 'A'.repeat(370000) })));
  // Guest cannot delete or modify after publish
  await assertFails(unauthDb.doc('publicNotices/n-guest').delete());
});

test('user profile and payment isolation still enforced cleanly', async () => {
  const db1 = testEnv.authenticatedContext('user-1').firestore();
  const db2 = testEnv.authenticatedContext('user-2').firestore();
  const initial = validUnpaidProfile('user-1');

  await assertSucceeds(db1.doc('users/user-1').set(initial));
  await assertFails(db2.doc('users/user-1').get());
  const firstPaidAt = new Date(Date.now() - 5000);
  const firstPaid = validPaidUpdate(initial, { paidAt: firstPaidAt, updatedAt: firstPaidAt });
  await assertSucceeds(db1.doc('users/user-1').set(firstPaid));
  await assertSucceeds(db1.doc('users/user-1/payments/pay-1').set(validPaymentRecord('user-1')));

  // Renewal after 5 months with a newer paidAt and new UTR succeeds
  const renewedAt = new Date(Date.now() - 1000);
  const renewed = validPaidUpdate(initial, {
    paidViaApp: 'Paytm',
    upiTransactionRef: '556677889900',
    paidAt: renewedAt,
    updatedAt: renewedAt,
  });
  await assertSucceeds(db1.doc('users/user-1').set(renewed));
  await assertSucceeds(db1.doc('users/user-1/payments/pay-2').set(validPaymentRecord('user-1', {
    upiApp: 'Paytm',
    transactionRef: '556677889900',
  })));

  // Backdating paidAt on a PAID profile is rejected
  await assertFails(db1.doc('users/user-1').set(validPaidUpdate(initial, {
    upiTransactionRef: '998877665544',
    paidAt: new Date(Date.now() - 60000),
    updatedAt: renewedAt,
  })));

  await assertFails(db1.doc('users/user-1').delete());
});

test('only verified admin email can update appConfig/global while all signed-in users can read it', async () => {
  const adminDb = testEnv
    .authenticatedContext('admin-uid', { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const spoofedUnverifiedDb = testEnv
    .authenticatedContext('spoof-uid', { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const regularUserDb = testEnv
    .authenticatedContext('user-1', { email: 'someone@example.com', email_verified: true })
    .firestore();

  // Regular user and unverified email cannot write appConfig/global
  await assertFails(regularUserDb.doc('appConfig/global').set(validAppConfig()));
  await assertFails(spoofedUnverifiedDb.doc('appConfig/global').set(validAppConfig()));

  // Verified admin can write valid appConfig/global
  await assertSucceeds(adminDb.doc('appConfig/global').set(validAppConfig()));

  // Admin cannot write non-Play-Store URLs (prevents malicious sideload links)
  await assertFails(
    adminDb.doc('appConfig/global').set(validAppConfig({ playStoreUrl: 'https://evil.example.com/app.apk' }))
  );

  // All signed-in users can read appConfig/global
  await assertSucceeds(regularUserDb.doc('appConfig/global').get());

  // Cannot delete appConfig/global
  await assertFails(adminDb.doc('appConfig/global').delete());
});

test('any signed-in user can publish and read public notices, while pinning and cross-user moderation are admin-only', async () => {
  const user1Db = testEnv
    .authenticatedContext('user-1', { email: 'u1@example.com', email_verified: true })
    .firestore();
  const user2Db = testEnv
    .authenticatedContext('user-2', { email: 'u2@example.com', email_verified: true })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext('admin-uid', { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  // Regular user cannot self-pin or forge another authorUid
  await assertFails(user1Db.doc('publicNotices/n-pin').set(validPublicNotice('user-1', { pinned: true })));
  await assertFails(user1Db.doc('publicNotices/n-forge').set(validPublicNotice('user-2')));
  // Invalid maps URL rejected
  await assertFails(user1Db.doc('publicNotices/n-url').set(validPublicNotice('user-1', { mapsUrl: 'javascript:alert(1)' })));

  // User 1 publishes valid notice
  await assertSucceeds(user1Db.doc('publicNotices/n-1').set(validPublicNotice('user-1')));

  // User 2 can read all public notices
  await assertSucceeds(user2Db.doc('publicNotices/n-1').get());
  await assertSucceeds(user2Db.collection('publicNotices').get());

  // User 2 cannot edit or delete User 1's notice
  await assertFails(user2Db.doc('publicNotices/n-1').update({ deceasedName: 'Tampered', updatedAt: new Date() }));
  await assertFails(user2Db.doc('publicNotices/n-1').delete());

  // User 1 cannot self-pin on update
  await assertFails(user1Db.doc('publicNotices/n-1').update({ pinned: true, updatedAt: new Date() }));

  // Verified Admin CAN pin/unpin and moderate (delete) any public notice
  await assertSucceeds(adminDb.doc('publicNotices/n-1').update({ pinned: true, updatedAt: new Date() }));
  await assertSucceeds(adminDb.doc('publicNotices/n-1').delete());
});

test('author can delete their own public notice', async () => {
  const user1Db = testEnv.authenticatedContext('user-1').firestore();
  await assertSucceeds(user1Db.doc('publicNotices/n-own').set(validPublicNotice('user-1')));
  await assertSucceeds(user1Db.doc('publicNotices/n-own').delete());
});

test('guests and signed-in users can read and post comments on published notices while moderation is author-or-admin only', async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const user1Db = testEnv.authenticatedContext('user-1', { email: 'u1@example.com', email_verified: true }).firestore();
  const user2Db = testEnv.authenticatedContext('user-2', { email: 'u2@example.com', email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext('admin-uid', { email: ADMIN_EMAIL, email_verified: true }).firestore();

  await assertSucceeds(user1Db.doc('publicNotices/n-comm').set(validPublicNotice('user-1')));

  const makeComment = (uid, extra = {}) => ({
    noticeId: 'n-comm',
    authorUid: uid,
    authorName: 'Sunil Raina',
    message: 'Om Shanti. Heartfelt condolences to the entire family.',
    createdAt: new Date(Date.now() - 1000),
    ...extra,
  });

  // Unauthenticated guest can read comments and post with valid guest_ UID, but cannot spoof a user UID
  await assertSucceeds(unauthDb.collection('publicNotices/n-comm/comments').get());
  await assertFails(unauthDb.doc('publicNotices/n-comm/comments/c-spoof').set(makeComment('user-2')));
  await assertSucceeds(unauthDb.doc('publicNotices/n-comm/comments/c-guest').set(makeComment('guest_reader12345')));

  // Forged authorUid, wrong noticeId, or empty message rejected
  await assertFails(user2Db.doc('publicNotices/n-comm/comments/c-forge').set(makeComment('user-1')));
  await assertFails(user2Db.doc('publicNotices/n-comm/comments/c-wrong').set(makeComment('user-2', { noticeId: 'other' })));
  await assertFails(user2Db.doc('publicNotices/n-comm/comments/c-empty').set(makeComment('user-2', { message: '' })));

  // User 2 posts valid comment and User 1 reads it
  await assertSucceeds(user2Db.doc('publicNotices/n-comm/comments/c-1').set(makeComment('user-2')));
  await assertSucceeds(user1Db.collection('publicNotices/n-comm/comments').get());

  // Comments are immutable (no update)
  await assertFails(user2Db.doc('publicNotices/n-comm/comments/c-1').update({ message: 'Edited' }));

  // User 1 cannot delete User 2's comment
  await assertFails(user1Db.doc('publicNotices/n-comm/comments/c-1').delete());

  // Author can delete own comment
  await assertSucceeds(user2Db.doc('publicNotices/n-comm/comments/c-1').delete());

  // Admin can moderate (delete) any user's or guest's comment
  await assertSucceeds(adminDb.doc('publicNotices/n-comm/comments/c-guest').delete());
});

test('default deny blocks arbitrary collections', async () => {
  const adminDb = testEnv
    .authenticatedContext('admin-uid', { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  await assertFails(adminDb.doc('otherCollection/doc1').set({ foo: 'bar' }));
});
