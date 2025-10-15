/*
 * Copyright 2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.restassured.petstore.workflow;

import io.restassured.petstore.models.Order;
import io.restassured.petstore.models.Pet;
import io.restassured.petstore.utils.BaseTest;
import io.restassured.response.Response;
import org.junit.Test;

import java.util.Arrays;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.Assert.*;

/**
 * Workflow Test: Store Management Workflow
 * JIRA: QT-27 - Admin Operations Workflow
 *
 * Test Scope: Test store administrator operations
 * Test Steps:
 * 1. Check current inventory
 * 2. Add new pets to store
 * 3. Update pet information
 * 4. Process pending orders
 * 5. Update order statuses
 * 6. Generate inventory report
 *
 * Expected Result: All admin operations succeed, data remains consistent
 */
public class WorkflowStoreManagementAPITest extends BaseTest {

    @Test
    public void testCompleteStoreManagementWorkflow() {
        System.out.println("=== Starting Complete Store Management Workflow ===\n");

        // Step 1: Check current inventory
        System.out.println("Step 1: Check current inventory");
        Response initialInventory = given()
                .spec(requestSpec)
                .when()
                .get("/store/inventory")
                .then()
                .statusCode(200)
                .extract()
                .response();

        Map<String, Integer> inventoryData = initialInventory.jsonPath().getMap("$");
        System.out.println("Current inventory statuses: " + inventoryData.keySet());
        System.out.println("Inventory snapshot retrieved successfully");

        // Step 2: Add new pets to store
        System.out.println("\nStep 2: Add new pets to store");
        long[] petIds = new long[3];
        String[] petNames = new String[3];

        for (int i = 0; i < 3; i++) {
            petIds[i] = generateUniqueId() + i;
            petNames[i] = generateUniqueName("StorePet") + i;

            Pet newPet = new Pet();
            newPet.setId(petIds[i]);
            newPet.setName(petNames[i]);
            newPet.setStatus("available");
            newPet.setPhotoUrls(Arrays.asList("http://example.com/store_pet_" + i + ".jpg"));

            given()
                    .spec(requestSpec)
                    .body(newPet)
                    .when()
                    .post("/pet")
                    .then()
                    .statusCode(200)
                    .body("id", equalTo(petIds[i]))
                    .body("status", equalTo("available"));

            System.out.println("Added pet " + (i + 1) + " to store: ID=" + petIds[i] + ", Name=" + petNames[i]);
        }

        // Step 3: Update pet information
        System.out.println("\nStep 3: Update pet information");
        Pet petToUpdate = new Pet();
        petToUpdate.setId(petIds[0]);
        petToUpdate.setName(petNames[0] + "_Updated");
        petToUpdate.setStatus("pending");
        petToUpdate.setPhotoUrls(Arrays.asList("http://example.com/updated_pet.jpg"));

        given()
                .spec(requestSpec)
                .body(petToUpdate)
                .when()
                .put("/pet")
                .then()
                .statusCode(200)
                .body("name", equalTo(petNames[0] + "_Updated"))
                .body("status", equalTo("pending"));

        System.out.println("Updated pet information: ID=" + petIds[0] + ", New status=pending");

        // Verify update persisted
        given()
                .spec(requestSpec)
                .pathParam("petId", petIds[0])
                .when()
                .get("/pet/{petId}")
                .then()
                .statusCode(200)
                .body("status", equalTo("pending"));

        // Step 4: Process pending orders (create orders for pets)
        System.out.println("\nStep 4: Process pending orders");
        long[] orderIds = new long[2];

        for (int i = 0; i < 2; i++) {
            orderIds[i] = generateUniqueId() + (i * 1000);
            Order order = new Order();
            order.setId(orderIds[i]);
            order.setPetId(petIds[i + 1]); // Use pet 2 and 3
            order.setQuantity(1);
            order.setStatus("placed");
            order.setComplete(false);

            given()
                    .spec(requestSpec)
                    .body(order)
                    .when()
                    .post("/store/order")
                    .then()
                    .statusCode(200)
                    .body("id", equalTo(orderIds[i]))
                    .body("status", equalTo("placed"));

            System.out.println("Processed order " + (i + 1) + ": ID=" + orderIds[i] + ", Pet ID=" + petIds[i + 1]);
        }

        // Step 5: Update order statuses
        System.out.println("\nStep 5: Update order statuses");

        // Verify orders and update associated pet status to "sold"
        for (int i = 0; i < 2; i++) {
            // Verify order
            given()
                    .spec(requestSpec)
                    .pathParam("orderId", orderIds[i])
                    .when()
                    .get("/store/order/{orderId}")
                    .then()
                    .statusCode(200)
                    .body("status", equalTo("placed"));

            // Update pet status to sold
            Pet soldPet = new Pet();
            soldPet.setId(petIds[i + 1]);
            soldPet.setName(petNames[i + 1]);
            soldPet.setStatus("sold");
            soldPet.setPhotoUrls(Arrays.asList("http://example.com/pet.jpg"));

            given()
                    .spec(requestSpec)
                    .body(soldPet)
                    .when()
                    .put("/pet")
                    .then()
                    .statusCode(200)
                    .body("status", equalTo("sold"));

            System.out.println("Updated order " + (i + 1) + " status and marked pet as sold");
        }

        // Step 6: Generate inventory report
        System.out.println("\nStep 6: Generate inventory report");
        Response finalInventory = given()
                .spec(requestSpec)
                .when()
                .get("/store/inventory")
                .then()
                .statusCode(200)
                .extract()
                .response();

        Map<String, Integer> finalInventoryData = finalInventory.jsonPath().getMap("$");
        System.out.println("Final inventory report:");
        System.out.println("Available statuses: " + finalInventoryData.keySet());
        System.out.println("Inventory report generated successfully");

        // Verify data consistency
        System.out.println("\nVerifying data consistency...");

        // Check pending pet
        given()
                .spec(requestSpec)
                .pathParam("petId", petIds[0])
                .when()
                .get("/pet/{petId}")
                .then()
                .statusCode(200)
                .body("status", equalTo("pending"));

        // Check sold pets
        for (int i = 1; i < 3; i++) {
            given()
                    .spec(requestSpec)
                    .pathParam("petId", petIds[i])
                    .when()
                    .get("/pet/{petId}")
                    .then()
                    .statusCode(200)
                    .body("status", equalTo("sold"));
        }

        System.out.println("Data consistency verified across all operations");

        System.out.println("\n✓ Complete Store Management Workflow Test PASSED: All admin operations successful");

        // Cleanup
        for (long orderId : orderIds) {
            given().spec(requestSpec).pathParam("orderId", orderId).when().delete("/store/order/{orderId}");
        }
        for (long petId : petIds) {
            given().spec(requestSpec).pathParam("petId", petId).when().delete("/pet/{petId}");
        }
    }

    @Test
    public void testBulkPetManagementOperations() {
        System.out.println("=== Testing Bulk Pet Management Operations ===\n");

        // Create multiple pets
        int bulkSize = 5;
        long[] petIds = new long[bulkSize];

        System.out.println("Creating " + bulkSize + " pets in bulk...");
        for (int i = 0; i < bulkSize; i++) {
            petIds[i] = generateUniqueId() + i;
            Pet pet = new Pet(petIds[i], generateUniqueName("BulkPet") + i, "available");
            pet.setPhotoUrls(Arrays.asList("http://example.com/bulk_" + i + ".jpg"));

            given()
                    .spec(requestSpec)
                    .body(pet)
                    .when()
                    .post("/pet")
                    .then()
                    .statusCode(200);
        }
        System.out.println("Created " + bulkSize + " pets");

        // Update all pets to pending status
        System.out.println("Updating all pets to 'pending' status...");
        for (int i = 0; i < bulkSize; i++) {
            Pet pet = new Pet(petIds[i], generateUniqueName("BulkPet") + i, "pending");
            pet.setPhotoUrls(Arrays.asList("http://example.com/bulk_" + i + ".jpg"));

            given()
                    .spec(requestSpec)
                    .body(pet)
                    .when()
                    .put("/pet")
                    .then()
                    .statusCode(200)
                    .body("status", equalTo("pending"));
        }
        System.out.println("Updated all pets to pending status");

        // Verify all updates
        System.out.println("Verifying all updates...");
        Response pendingPets = given()
                .spec(requestSpec)
                .queryParam("status", "pending")
                .when()
                .get("/pet/findByStatus")
                .then()
                .statusCode(200)
                .extract()
                .response();

        List<Pet> pendingList = Arrays.asList(pendingPets.as(Pet[].class));
        long matchCount = pendingList.stream()
                .filter(p -> Arrays.stream(petIds).anyMatch(id -> id == p.getId()))
                .count();

        assertTrue("All bulk pets should be in pending status", matchCount == bulkSize);
        System.out.println("Verified all " + bulkSize + " pets are in pending status");

        System.out.println("✓ Bulk Pet Management Operations Test PASSED");

        // Cleanup
        for (long petId : petIds) {
            given().spec(requestSpec).pathParam("petId", petId).when().delete("/pet/{petId}");
        }
    }

    @Test
    public void testOrderProcessingWorkflow() {
        System.out.println("=== Testing Order Processing Workflow ===\n");

        // Create pet
        long petId = generateUniqueId();
        Pet pet = new Pet(petId, generateUniqueName("OrderPet"), "available");
        pet.setPhotoUrls(Arrays.asList("http://example.com/order_pet.jpg"));

        given()
                .spec(requestSpec)
                .body(pet)
                .when()
                .post("/pet")
                .then()
                .statusCode(200);

        System.out.println("Created pet for order processing");

        // Create order
        long orderId = generateUniqueId();
        Order order = new Order(orderId, petId, 1, "placed");

        given()
                .spec(requestSpec)
                .body(order)
                .when()
                .post("/store/order")
                .then()
                .statusCode(200);

        System.out.println("Created order ID: " + orderId);

        // Process order - verify it exists
        given()
                .spec(requestSpec)
                .pathParam("orderId", orderId)
                .when()
                .get("/store/order/{orderId}")
                .then()
                .statusCode(200)
                .body("id", equalTo(orderId))
                .body("petId", equalTo(petId))
                .body("status", equalTo("placed"));

        System.out.println("Order processed and verified");

        // Update pet status to reflect order completion
        pet.setStatus("sold");
        given()
                .spec(requestSpec)
                .body(pet)
                .when()
                .put("/pet")
                .then()
                .statusCode(200)
                .body("status", equalTo("sold"));

        System.out.println("Pet status updated to 'sold'");

        System.out.println("✓ Order Processing Workflow Test PASSED");

        // Cleanup
        given().spec(requestSpec).pathParam("orderId", orderId).when().delete("/store/order/{orderId}");
        given().spec(requestSpec).pathParam("petId", petId).when().delete("/pet/{petId}");
    }
}
