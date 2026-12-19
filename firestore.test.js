const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validRecipePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    title: "Creamy Tuscan Pasta",
    description: "Sun-dried tomatoes, garlic, and spinach in a velvety parmesan sauce.",
    category: "Dinner",
    servings: 4,
    prepTimeMinutes: 10,
    cookTimeMinutes: 20,
    photoUrl: "",
    localPhotoPath: "",
    photoThumbnailBase64: "",
    sourceUrl: "https://www.instagram.com/p/example/",
    sourcePlatform: "Instagram",
    ingredients: [
      { quantity: 12.0, unit: "oz", name: "penne pasta", note: "" },
      { quantity: 2.0, unit: "cups", name: "baby spinach", note: "packed" },
    ],
    directions: [
      "Boil pasta in salted water until al dente.",
      "Simmer garlic, sun-dried tomatoes, and cream, then toss with pasta.",
    ],
    notes: "Save 1/2 cup pasta water to adjust sauce consistency.",
    calories: 520,
    proteinGrams: 22.5,
    carbsGrams: 58.0,
    fatGrams: 21.0,
    fiberGrams: 4.5,
    sugarGrams: 5.0,
    sodiumMg: 610,
    favorite: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot list, read, or write recipes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/recipes`).get());
  await assertFails(
    unauthDb
      .collection(`users/${ALICE_UID}/recipes`)
      .doc("recipe_1")
      .set(validRecipePayload(ALICE_UID))
  );
});

test("Authenticated owner can create, list, get, partially update, and delete own recipe", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const recipesCol = aliceDb.collection(`users/${ALICE_UID}/recipes`);

  // Empty list query succeeds without undefined existing() property errors
  await assertSucceeds(recipesCol.get());

  // Create valid recipe without @DocumentId `id` field
  await assertSucceeds(recipesCol.doc("recipe_1").set(validRecipePayload(ALICE_UID)));

  // Get and list succeed
  await assertSucceeds(recipesCol.doc("recipe_1").get());
  await assertSucceeds(recipesCol.get());

  // Toggle favorite partial update succeeds
  await assertSucceeds(
    recipesCol.doc("recipe_1").update({
      favorite: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Notes partial update succeeds
  await assertSucceeds(
    recipesCol.doc("recipe_1").update({
      notes: "Added crushed red pepper flakes.",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Photo partial update succeeds
  await assertSucceeds(
    recipesCol.doc("recipe_1").update({
      photoUrl: "",
      localPhotoPath: "/data/user/0/app/files/recipe_photos/recipe_1.jpg",
      photoThumbnailBase64: "abc123",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Delete succeeds
  await assertSucceeds(recipesCol.doc("recipe_1").delete());
});

test("Authenticated user cannot read, write, or delete another user's recipes", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection(`users/${BOB_UID}/recipes`)
      .doc("bob_recipe")
      .set(validRecipePayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobRecipes = aliceDb.collection(`users/${BOB_UID}/recipes`);

  await assertFails(bobRecipes.get());
  await assertFails(bobRecipes.doc("bob_recipe").get());
  await assertFails(
    bobRecipes.doc("bob_recipe").update({
      favorite: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobRecipes.doc("bob_recipe").delete());
});

test("Rejects ghost fields, @DocumentId id field, tampered timestamps, and immutable createdAt changes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const recipesCol = aliceDb.collection(`users/${ALICE_UID}/recipes`);

  // Reject unexpected @DocumentId `id` or ghost field
  await assertFails(
    recipesCol.doc("recipe_bad_id").set(validRecipePayload(ALICE_UID, { id: "recipe_bad_id" }))
  );
  await assertFails(
    recipesCol.doc("recipe_ghost").set(validRecipePayload(ALICE_UID, { isAdmin: true }))
  );

  // Reject future timestamp
  await assertFails(
    recipesCol
      .doc("recipe_future")
      .set(validRecipePayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Reject invalid title length or servings <= 0
  await assertFails(
    recipesCol.doc("recipe_empty_title").set(validRecipePayload(ALICE_UID, { title: "" }))
  );
  await assertFails(
    recipesCol.doc("recipe_zero_servings").set(validRecipePayload(ALICE_UID, { servings: 0 }))
  );

  // Create valid doc then test immutable createdAt / userId rejection on update
  await assertSucceeds(recipesCol.doc("recipe_valid").set(validRecipePayload(ALICE_UID)));
  await assertFails(
    recipesCol.doc("recipe_valid").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    recipesCol.doc("recipe_valid").update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
