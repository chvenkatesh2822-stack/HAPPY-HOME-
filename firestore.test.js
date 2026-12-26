const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_venkatesh_01";
const ADMIN_EMAIL = "chvenkatesh2822@gmail.com";
const SPOOF_ADMIN_UID = "spoof_admin_02";
const BOB_UID = "bob_tech_02";
const CHARLIE_UID = "charlie_tech_03";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminDb() {
  return testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function spoofAdminDb() {
  return testEnv
    .authenticatedContext(SPOOF_ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
}

function techDb(uid = BOB_UID, email = "bob@example.com") {
  return testEnv
    .authenticatedContext(uid, { email, email_verified: true })
    .firestore();
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any HAPPY HOME data", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("spareParts").get());
  await assertFails(db.collection("partSuggestions").get());
  await assertFails(db.collection("marketplaceListings").get());
  await assertFails(db.collection("marketplaceContacts").get());
  await assertFails(db.collection("paymentRequests").get());
  await assertFails(db.collection("userEntitlements").get());
  await assertFails(db.doc("publicConfig/payment").get());
  await assertFails(db.collection("videos").get());
  await assertFails(db.collection("videoSuggestions").get());
  await assertFails(db.collection(`users/${ADMIN_UID}/service_jobs`).get());
  await assertFails(db.collection(`users/${ADMIN_UID}/spare_parts`).get());
  await assertFails(db.collection("serviceLogs").get());
  await assertFails(db.collection("customers").get());
  await assertFails(db.collection("expenses").get());
  await assertFails(db.collection("settings").get());
});

test("Unverified spoofed Admin email is denied Admin privileges", async () => {
  const db = spoofAdminDb();
  const ts = new Date(Date.now() - 5000);
  await assertFails(
    db.doc("spareParts/p1").set({
      name: "Fake Part",
      applianceType: "AC",
      mrp: 500,
      quantity: 2,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    db.doc("videos/v1").set({
      title: "Fake Video",
      platform: "YOUTUBE",
      originalUrl: "https://youtu.be/dQw4w9WgXcQ",
      applianceType: "AC",
      favorite: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(db.collection("videoSuggestions").get());
  await assertFails(db.collection(`users/${SPOOF_ADMIN_UID}/service_jobs`).get());
  await assertFails(db.collection("serviceLogs").get());
});

test("Shared spareParts: Technicians read MRP only; Admin CRUDs; buy/sell fields rejected", async () => {
  const ts = new Date(Date.now() - 10000);
  const tsUpdate = new Date(Date.now() - 1000);
  const aDb = adminDb();
  const bDb = techDb();

  // Admin creates public spare part (NO purchasePrice / sellingPrice)
  await assertSucceeds(
    aDb.doc("spareParts/part_1").set({
      name: "Defrost Thermostat Bimetal",
      brand: "LG",
      modelNumber: "GL-292",
      partCode: "TH-101",
      applianceType: "REFRIGERATOR",
      mrp: 350,
      quantity: 8,
      lowStockThreshold: 2,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Wholesale fields MUST be rejected in public spareParts
  await assertFails(
    aDb.doc("spareParts/part_leak").set({
      name: "PCB Inverter",
      applianceType: "AC",
      mrp: 4500,
      purchasePrice: 2100,
      sellingPrice: 3800,
      quantity: 3,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Technician can read and list shared spareParts
  await assertSucceeds(bDb.doc("spareParts/part_1").get());
  await assertSucceeds(bDb.collection("spareParts").get());

  // Technician CANNOT create, update, or delete spareParts
  await assertFails(
    bDb.doc("spareParts/part_2").set({
      name: "Tampered Part",
      applianceType: "AC",
      mrp: 100,
      quantity: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bDb.doc("spareParts/part_1").update({ mrp: 1, updatedAt: tsUpdate })
  );
  await assertFails(bDb.doc("spareParts/part_1").delete());

  // Admin can update and delete
  await assertSucceeds(
    aDb.doc("spareParts/part_1").update({ mrp: 390, updatedAt: tsUpdate })
  );
  await assertSucceeds(aDb.doc("spareParts/part_1").delete());
});

test("Community Videos: Likes, Comments (own or Admin delete), and Suggestions queue RBAC", async () => {
  const ts = new Date(Date.now() - 10000);
  const tsUpdate = new Date(Date.now() - 1000);
  const aDb = adminDb();
  const bDb = techDb(BOB_UID, "bob@example.com");
  const cDb = techDb(CHARLIE_UID, "charlie@example.com");

  // Admin publishes a video; Technician cannot
  await assertSucceeds(
    aDb.doc("videos/vid_1").set({
      title: "LG Split AC CH38 Fix",
      platform: "YOUTUBE",
      originalUrl: "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
      externalVideoId: "dQw4w9WgXcQ",
      applianceType: "AC",
      brand: "LG",
      errorCode: "CH38",
      creatorName: "Venkatesh Chinthala",
      creatorYoutube: "@HappyHomeTech",
      creatorInstagram: "@Papam Pillodu",
      favorite: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aDb.doc("videos/vid_1").update({
      creatorName: "Venkatesh Chinthala",
      creatorYoutube: "https://www.youtube.com/@HappyHomeTech",
      creatorInstagram: "@Papam Pillodu",
      updatedAt: tsUpdate,
    })
  );
  await assertFails(
    bDb.doc("videos/vid_hack").set({
      title: "Hack",
      platform: "YOUTUBE",
      originalUrl: "https://youtu.be/dQw4w9WgXcQ",
      applianceType: "AC",
      favorite: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(bDb.collection("videos").get());
  await assertFails(bDb.doc("videos/vid_1").update({ title: "Edited", updatedAt: tsUpdate }));
  await assertFails(bDb.doc("videos/vid_1").delete());

  // Likes: Bob creates/deletes own like; cannot spoof Charlie's like
  await assertSucceeds(
    bDb.doc(`videos/vid_1/likes/${BOB_UID}`).set({
      userId: BOB_UID,
      userName: "Bob",
      createdAt: ts,
    })
  );
  await assertFails(
    bDb.doc(`videos/vid_1/likes/${CHARLIE_UID}`).set({
      userId: CHARLIE_UID,
      userName: "Charlie",
      createdAt: ts,
    })
  );
  await assertSucceeds(bDb.collection("videos/vid_1/likes").get());
  await assertFails(cDb.doc(`videos/vid_1/likes/${BOB_UID}`).delete());
  await assertSucceeds(bDb.doc(`videos/vid_1/likes/${BOB_UID}`).delete());

  // Comments: Bob posts; Charlie cannot delete Bob's; Admin can delete any; Bob can delete own
  await assertSucceeds(
    bDb.doc("videos/vid_1/comments/cmt_1").set({
      authorUid: BOB_UID,
      authorName: "Bob",
      authorEmail: "bob@example.com",
      text: "చాలా ఉపయోగకరమైన వీడియో!",
      createdAt: ts,
    })
  );
  await assertSucceeds(
    bDb.doc("videos/vid_1/comments/cmt_2").set({
      authorUid: BOB_UID,
      authorName: "Bob",
      text: "Thanks for sharing",
      createdAt: ts,
    })
  );
  await assertSucceeds(cDb.collection("videos/vid_1/comments").get());
  await assertFails(cDb.doc("videos/vid_1/comments/cmt_1").delete());
  await assertFails(
    bDb.doc("videos/vid_1/comments/cmt_1").update({ text: "edited" })
  );
  // Bob deletes his own comment cmt_2
  await assertSucceeds(bDb.doc("videos/vid_1/comments/cmt_2").delete());
  // Admin deletes Bob's comment cmt_1
  await assertSucceeds(aDb.doc("videos/vid_1/comments/cmt_1").delete());

  // Video Suggestions: Technician creates PENDING; cannot read all / update / delete / create APPROVED
  await assertSucceeds(
    bDb.doc("videoSuggestions/sug_1").set({
      title: "Samsung Fridge PCB Check",
      url: "https://youtu.be/dQw4w9WgXcQ",
      platform: "YOUTUBE",
      applianceType: "REFRIGERATOR",
      brand: "Samsung",
      noteToAdmin: "Helpful for technicians",
      creatorName: "Bob Tech",
      creatorYoutube: "@BobACRepairs",
      creatorInstagram: "@bob_repairs",
      submittedByUid: BOB_UID,
      submittedByName: "Bob",
      submittedByEmail: "bob@example.com",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bDb.doc("videoSuggestions/sug_auto").set({
      title: "Auto approved",
      submittedByUid: BOB_UID,
      status: "APPROVED",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bDb.collection("videoSuggestions").get());
  await assertFails(bDb.doc("videoSuggestions/sug_1").get());
  await assertFails(
    bDb.doc("videoSuggestions/sug_1").update({ status: "APPROVED", updatedAt: tsUpdate })
  );
  await assertFails(bDb.doc("videoSuggestions/sug_1").delete());

  // Admin reads, approves, and deletes suggestions
  await assertSucceeds(aDb.collection("videoSuggestions").get());
  await assertSucceeds(
    aDb.doc("videoSuggestions/sug_1").update({ status: "APPROVED", updatedAt: tsUpdate })
  );
  await assertSucceeds(aDb.doc("videoSuggestions/sug_1").delete());
});

test("Private business data & root guards strictly Admin-only; Technicians retain own AI chats", async () => {
  const ts = new Date(Date.now() - 10000);
  const tsUpdate = new Date(Date.now() - 1000);
  const aDb = adminDb();
  const bDb = techDb(BOB_UID, "bob@example.com");

  // Technician blocked from private business root collections & Admin's user subtree
  await assertFails(bDb.collection("serviceLogs").get());
  await assertFails(bDb.collection("customers").get());
  await assertFails(bDb.collection("expenses").get());
  await assertFails(bDb.collection("settings").get());
  await assertFails(bDb.collection(`users/${ADMIN_UID}/service_jobs`).get());
  await assertFails(bDb.collection(`users/${ADMIN_UID}/customers`).get());
  await assertFails(bDb.collection(`users/${BOB_UID}/service_jobs`).get());
  await assertFails(bDb.collection(`users/${BOB_UID}/spare_parts`).get());

  // Technician CAN use their own AI Assistant conversations & messages
  await assertSucceeds(
    bDb.doc(`users/${BOB_UID}/ai_conversations/c1`).set({
      title: "AC CH38 Help",
      lastMessagePreview: "Check indoor sensor",
      language: "te",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bDb.doc(`users/${BOB_UID}/ai_conversations/c1/messages/m1`).set({
      role: "user",
      text: "CH38 ఎర్రర్ ఏంటి?",
      imageAttached: false,
      createdAt: ts,
    })
  );
  // Admin cannot read Bob's private AI chat
  await assertFails(aDb.doc(`users/${BOB_UID}/ai_conversations/c1`).get());

  // Admin can CRUD private customers, spare_parts (with buy/sell), MRP audit, and full 39-field service_jobs
  await assertSucceeds(
    aDb.doc(`users/${ADMIN_UID}/customers/cust_1`).set({
      name: "Ramesh Reddy",
      phone: "+919876543210",
      normalizedPhone: "9876543210",
      village: "Naidupeta",
      mandal: "Naidupeta",
      district: "Tirupati",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aDb.doc(`users/${ADMIN_UID}/spare_parts/part_1`).set({
      name: "AC Run Capacitor 45uF",
      brand: "Tibcon",
      applianceType: "AC",
      mrp: 450,
      purchasePrice: 210,
      sellingPrice: 380,
      quantity: 10,
      lowStockThreshold: 3,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aDb.doc(`users/${ADMIN_UID}/mrp_audit_history/audit_1`).set({
      partId: "part_1",
      partName: "AC Run Capacitor 45uF",
      oldMrp: 450,
      newMrp: 480,
      changedByUid: ADMIN_UID,
      changedByEmail: ADMIN_EMAIL,
      changedAt: tsUpdate,
    })
  );
  await assertFails(
    aDb.doc(`users/${ADMIN_UID}/mrp_audit_history/audit_1`).update({ newMrp: 100 })
  );
  await assertFails(
    aDb.doc(`users/${ADMIN_UID}/mrp_audit_history/audit_1`).delete()
  );

  await assertSucceeds(
    aDb.doc(`users/${ADMIN_UID}/service_jobs/job_1`).set({
      jobCode: "HH-1001",
      invoiceNumber: "INV-2026-1001",
      customerId: "cust_1",
      customerName: "Ramesh Reddy",
      customerPhone: "+919876543210",
      normalizedPhone: "9876543210",
      alternatePhone: "9848011223",
      address: "Gandhi Nagar",
      village: "Naidupeta",
      mandal: "Naidupeta",
      district: "Tirupati",
      applianceType: "AC",
      brand: "LG",
      modelNumber: "LS-Q18YNZA",
      normalizedModel: "LSQ18YNZA",
      serialNumber: "304KNPQ1234",
      errorCode: "E1",
      problemDescription: "Cooling stops after 5 min",
      diagnosis: "Weak capacitor",
      repairNotes: "Replaced 45uF capacitor",
      status: "IN_PROGRESS",
      spareParts: [{ partId: "part_1", partName: "Capacitor", qty: 1, price: 380 }],
      sparePartsTotal: 380,
      serviceAmount: 500,
      discount: 80,
      grandTotal: 800,
      paidAmount: 500,
      pendingAmount: 300,
      paymentStatus: "PARTIAL",
      warrantyDays: 90,
      warrantyExpiryMillis: Date.now() + 90 * 86400000,
      warrantyDetails: "90 days capacitor warranty",
      photoPaths: ["/data/user/0/photo1.jpg"],
      gpsLat: 13.9045,
      gpsLng: 79.8972,
      gpsMapsUrl: "https://maps.google.com/?q=13.9045,79.8972",
      jobDateMillis: Date.now() - 86400000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject ghost field & future timestamp
  await assertFails(
    aDb.doc(`users/${ADMIN_UID}/service_jobs/job_2`).set({
      id: "job_2",
      jobCode: "HH-1002",
      customerName: "Bad",
      customerPhone: "999",
      applianceType: "AC",
      status: "PENDING",
      grandTotal: 0,
      paidAmount: 0,
      pendingAmount: 0,
      paymentStatus: "UNPAID",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aDb.doc(`users/${ADMIN_UID}/expenses/exp_future`).set({
      category: "PETROL",
      amount: 200,
      expenseDateMillis: Date.now(),
      inventoryPurchase: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Community partSuggestions: pending approval queue, owner read, Admin-only approve/delete", async () => {
  const ts = new Date(Date.now() - 10000);
  const tsUpdate = new Date(Date.now() - 1000);
  const aDb = adminDb();
  const bDb = techDb(BOB_UID, "bob@example.com");
  const cDb = techDb(CHARLIE_UID, "charlie@example.com");

  // Bob submits a pending suggestion
  await assertSucceeds(
    bDb.doc("partSuggestions/ps_1").set({
      partName: "LG Outdoor PCB",
      brand: "LG",
      modelNumber: "LS-Q18",
      applianceType: "AC",
      mrp: 4200,
      problemNotes: "Check relay solder joints for CH05 error",
      photoBase64: "",
      submittedByUid: BOB_UID,
      submittedByName: "Bob",
      submittedByEmail: "bob@example.com",
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Technician cannot auto-approve on create
  await assertFails(
    bDb.doc("partSuggestions/ps_auto").set({
      partName: "Hack Part",
      applianceType: "AC",
      mrp: 100,
      submittedByUid: BOB_UID,
      status: "approved",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob can read own pending; Charlie CANNOT read Bob's pending; unfiltered list fails for Charlie
  await assertSucceeds(bDb.doc("partSuggestions/ps_1").get());
  await assertSucceeds(
    bDb.collection("partSuggestions").where("submittedByUid", "==", BOB_UID).get()
  );
  await assertFails(cDb.doc("partSuggestions/ps_1").get());
  await assertFails(cDb.collection("partSuggestions").get());

  // Technician cannot approve/update/delete
  await assertFails(
    bDb.doc("partSuggestions/ps_1").update({ status: "approved", updatedAt: tsUpdate })
  );
  await assertFails(bDb.doc("partSuggestions/ps_1").delete());

  // Admin reads all and approves ps_1
  await assertSucceeds(aDb.collection("partSuggestions").get());
  await assertSucceeds(
    aDb.doc("partSuggestions/ps_1").update({ status: "approved", updatedAt: tsUpdate })
  );

  // Now Charlie can read approved suggestion & list approved
  await assertSucceeds(cDb.doc("partSuggestions/ps_1").get());
  await assertSucceeds(
    cDb.collection("partSuggestions").where("status", "==", "approved").get()
  );

  // Admin can delete
  await assertSucceeds(aDb.doc("partSuggestions/ps_1").delete());
});

test("Marketplace Listings & Monetized Contact Lock: zero phone leak, Pro/unlock/owner/Admin enforced", async () => {
  const ts = new Date(Date.now() - 10000);
  const tsUpdate = new Date(Date.now() - 1000);
  const aDb = adminDb();
  const sellerDb = techDb(BOB_UID, "bob@example.com");
  const buyerDb = techDb(CHARLIE_UID, "charlie@example.com");

  // Phone number field on public listing MUST be rejected
  await assertFails(
    sellerDb.doc("marketplaceListings/ml_leak").set({
      title: "Used Compressor",
      listingType: "SELL",
      applianceType: "AC",
      condition: "USED",
      price: 2500,
      cityArea: "Tirupati",
      phone: "9876543210",
      sellerUid: BOB_UID,
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Seller creates pending listing + protected contact doc
  await assertSucceeds(
    sellerDb.doc("marketplaceListings/ml_1").set({
      title: "LG Split AC Fan Motor",
      listingType: "SELL",
      applianceType: "AC",
      brand: "LG",
      modelNumber: "LS-Q18",
      condition: "USED",
      price: 1200,
      cityArea: "Naidupeta",
      description: "Tested working",
      photoBase64: "",
      sellerUid: BOB_UID,
      sellerName: "Bob",
      sellerEmail: "bob@example.com",
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    sellerDb.doc("marketplaceContacts/ml_1").set({
      listingId: "ml_1",
      sellerUid: BOB_UID,
      phone: "9876543210",
      whatsapp: "9876543210",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Second listing for testing single-unlock scoping
  await assertSucceeds(
    sellerDb.doc("marketplaceListings/ml_2").set({
      title: "Samsung Fridge PCB",
      listingType: "SELL",
      applianceType: "PCB",
      condition: "NEW",
      price: 2800,
      cityArea: "Nellore",
      sellerUid: BOB_UID,
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    sellerDb.doc("marketplaceContacts/ml_2").set({
      listingId: "ml_2",
      sellerUid: BOB_UID,
      phone: "9123456789",
      whatsapp: "9123456789",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Non-admin cannot approve or change price
  await assertFails(
    sellerDb.doc("marketplaceListings/ml_1").update({ status: "approved", updatedAt: tsUpdate })
  );
  await assertFails(
    buyerDb.doc("marketplaceListings/ml_1").get()
  );

  // Admin approves ml_1 and ml_2
  await assertSucceeds(
    aDb.doc("marketplaceListings/ml_1").update({ status: "approved", updatedAt: tsUpdate })
  );
  await assertSucceeds(
    aDb.doc("marketplaceListings/ml_2").update({ status: "approved", updatedAt: tsUpdate })
  );

  // Buyer can browse approved listings
  await assertSucceeds(
    buyerDb.collection("marketplaceListings").where("status", "==", "approved").get()
  );

  // Contact lock checks:
  // Free buyer DENIED reading seller contacts or listing contacts collection
  await assertFails(buyerDb.doc("marketplaceContacts/ml_1").get());
  await assertFails(buyerDb.collection("marketplaceContacts").get());

  // Listing owner & Admin ALLOWED
  await assertSucceeds(sellerDb.doc("marketplaceContacts/ml_1").get());
  await assertSucceeds(aDb.doc("marketplaceContacts/ml_1").get());
  await assertSucceeds(aDb.collection("marketplaceContacts").get());

  // Single contact unlock: Buyer cannot self-grant
  await assertFails(
    buyerDb.doc(`userEntitlements/${CHARLIE_UID}/unlockedContacts/ml_1`).set({
      listingId: "ml_1",
      unlockedAt: ts,
    })
  );
  // Admin grants single contact unlock for ml_1
  await assertSucceeds(
    aDb.doc(`userEntitlements/${CHARLIE_UID}/unlockedContacts/ml_1`).set({
      listingId: "ml_1",
      unlockedAt: tsUpdate,
    })
  );
  // Buyer can now read ml_1 contact, STILL DENIED ml_2 contact!
  await assertSucceeds(buyerDb.doc("marketplaceContacts/ml_1").get());
  await assertFails(buyerDb.doc("marketplaceContacts/ml_2").get());

  // Expired Pro plan: Admin sets past expiry -> Buyer STILL DENIED ml_2
  await assertSucceeds(
    aDb.doc(`userEntitlements/${CHARLIE_UID}`).set({
      proActive: true,
      proExpiryMillis: Date.now() - 60000,
      updatedAt: tsUpdate,
    })
  );
  await assertFails(buyerDb.doc("marketplaceContacts/ml_2").get());

  // Active Pro plan: Admin sets future expiry -> Buyer ALLOWED ml_2!
  await assertSucceeds(
    aDb.doc(`userEntitlements/${CHARLIE_UID}`).set({
      proActive: true,
      proExpiryMillis: Date.now() + 30 * 86400000,
      updatedAt: tsUpdate,
    })
  );
  await assertSucceeds(buyerDb.doc("marketplaceContacts/ml_2").get());

  // Admin can delete listing
  await assertSucceeds(aDb.doc("marketplaceListings/ml_2").delete());
});

test("UPI paymentRequests & userEntitlements: strict user-create/Admin-approve RBAC", async () => {
  const ts = new Date(Date.now() - 10000);
  const tsUpdate = new Date(Date.now() - 1000);
  const aDb = adminDb();
  const bDb = techDb(BOB_UID, "bob@example.com");
  const cDb = techDb(CHARLIE_UID, "charlie@example.com");

  // Bob submits valid single contact request (₹49 + listingId)
  await assertSucceeds(
    bDb.doc("paymentRequests/pay_single").set({
      userId: BOB_UID,
      userEmail: "bob@example.com",
      userName: "Bob",
      planType: "SINGLE_CONTACT",
      amount: 49,
      listingId: "ml_1",
      listingTitle: "LG Fan Motor",
      utrNumber: "432198765432",
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob submits valid monthly pro request (₹299)
  await assertSucceeds(
    bDb.doc("paymentRequests/pay_pro").set({
      userId: BOB_UID,
      userEmail: "bob@example.com",
      userName: "Bob",
      planType: "MONTHLY_PRO",
      amount: 299,
      utrNumber: "987654321098",
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Wrong amount MUST be rejected
  await assertFails(
    bDb.doc("paymentRequests/pay_cheap").set({
      userId: BOB_UID,
      planType: "MONTHLY_PRO",
      amount: 1,
      utrNumber: "111222333444",
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Screenshot-only proof (no UTR) MUST succeed
  await assertSucceeds(
    bDb.doc("paymentRequests/pay_shot").set({
      userId: BOB_UID,
      userEmail: "bob@example.com",
      planType: "MONTHLY_PRO",
      amount: 299,
      screenshotBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+ip1sAAAAASUVORK5CYII=",
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Empty proof (no UTR and no screenshot) MUST be rejected
  await assertFails(
    bDb.doc("paymentRequests/pay_empty").set({
      userId: BOB_UID,
      planType: "MONTHLY_PRO",
      amount: 299,
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Pre-approved status MUST be rejected
  await assertFails(
    bDb.doc("paymentRequests/pay_fake").set({
      userId: BOB_UID,
      planType: "MONTHLY_PRO",
      amount: 299,
      utrNumber: "111222333445",
      status: "approved",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob can read own requests; Charlie cannot read Bob's; Bob cannot approve own
  await assertSucceeds(
    bDb.collection("paymentRequests").where("userId", "==", BOB_UID).get()
  );
  await assertFails(cDb.doc("paymentRequests/pay_pro").get());
  await assertFails(cDb.collection("paymentRequests").get());
  await assertFails(
    bDb.doc("paymentRequests/pay_pro").update({ status: "approved", updatedAt: tsUpdate })
  );

  // Bob cannot write own entitlement
  await assertFails(
    bDb.doc(`userEntitlements/${BOB_UID}`).set({
      proActive: true,
      proExpiryMillis: Date.now() + 86400000,
    })
  );

  // Admin reads all and approves pay_pro (cannot alter amount)
  await assertSucceeds(aDb.collection("paymentRequests").get());
  await assertFails(
    aDb.doc("paymentRequests/pay_pro").update({ amount: 0, status: "approved", updatedAt: tsUpdate })
  );
  await assertSucceeds(
    aDb.doc("paymentRequests/pay_pro").update({ status: "approved", updatedAt: tsUpdate })
  );
  // Bob can read own entitlement doc
  await assertSucceeds(bDb.doc(`userEntitlements/${BOB_UID}`).get());
  // Charlie CANNOT read Bob's entitlement doc
  await assertFails(cDb.doc(`userEntitlements/${BOB_UID}`).get());
});

test("publicConfig/payment: ALL signed-in users can read QR/UPI; ONLY verified Admin can write", async () => {
  const ts = new Date(Date.now() - 5000);
  const tsUpdate = new Date(Date.now() - 1000);
  const aDb = adminDb();
  const spoofDb = spoofAdminDb();
  const bDb = techDb(BOB_UID, "bob@example.com");

  // Technician & unverified spoofed Admin CANNOT write/create publicConfig/payment
  await assertFails(
    bDb.doc("publicConfig/payment").set({
      upiId: "attacker@ybl",
      payeeName: "Fake",
      qrImageBase64: "",
      updatedAt: ts,
    })
  );
  await assertFails(
    spoofDb.doc("publicConfig/payment").set({
      upiId: "spoof@ybl",
      payeeName: "Spoof",
      qrImageBase64: "",
      updatedAt: ts,
    })
  );

  // Verified Admin can upload QR config
  await assertSucceeds(
    aDb.doc("publicConfig/payment").set({
      upiId: "happyhome@ybl",
      payeeName: "HAPPY HOMES",
      qrImageBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+ip1sAAAAASUVORK5CYII=",
      updatedAt: ts,
    })
  );

  // Any signed-in Technician can read publicConfig/payment
  await assertSucceeds(bDb.doc("publicConfig/payment").get());

  // Technician CANNOT modify or delete
  await assertFails(
    bDb.doc("publicConfig/payment").update({ upiId: "hack@ybl", updatedAt: tsUpdate })
  );
  await assertFails(bDb.doc("publicConfig/payment").delete());

  // Extra unexpected field rejected even for Admin
  await assertFails(
    aDb.doc("publicConfig/payment").set({
      upiId: "happyhome@ybl",
      payeeName: "HAPPY HOMES",
      qrImageBase64: "",
      secretKey: "nope",
      updatedAt: tsUpdate,
    })
  );

  // Admin can update and delete
  await assertSucceeds(
    aDb.doc("publicConfig/payment").update({ upiId: "happyhome@oksbi", updatedAt: tsUpdate })
  );
  await assertSucceeds(aDb.doc("publicConfig/payment").delete());
});


