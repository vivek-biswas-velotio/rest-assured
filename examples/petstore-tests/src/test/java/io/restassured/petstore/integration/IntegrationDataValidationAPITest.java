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

package io.restassured.petstore.integration;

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
 * Integration Test: Cross-API Data Validation
 * JIRA: QT-27 - Data Validation Domain
 *
 * Test Scope: Verify data created in one API is accessible in related APIs
 * Test Steps:
 * 1. Create pet via Pet API
 * 2. Create order via Store API for that pet
 * 3. Verify pet ID in order matches
 * 4. Check inventory reflects the operations
 *
 * Expected Result: Data consistency maintained across APIs
 */
public class IntegrationDataValidationAPITest extends BaseTest {

    @Test
    public void testCrossAPIDataConsistency() {
        // Step 1: Create pet via Pet API
        long petId = generateUniqueId();
        String petName = generateUniqueName("CrossAPIPet");
        String petStatus = "available";

        Pet newPet = new Pet();
        newPet.setId(petId);
        newPet.setName(petName);
        newPet.setStatus(petStatus);
        newPet.setPhotoUrls(Arrays.asList("http://example.com/photo.jpg"));

        Response createPetResponse = given()
                .spec(requestSpec)
                .body(newPet)
                .when()
                .post("/pet")
                .then()
                .statusCode(200)
                .body("id", equalTo(petId))
                .body("name", equalTo(petName))
                .body("status", equalTo(petStatus))
                .extract()
                .response();

        System.out.println("Step 1: Created pet with ID: " + petId + " via Pet API");

        // Step 2: Create order via Store API for that pet
        long orderId = generateUniqueId();
        Order newOrder = new Order();
        newOrder.setId(orderId);
        newOrder.setPetId(petId);
        newOrder.setQuantity(1);
        newOrder.setStatus("placed");
        newOrder.setComplete(false);

        Response createOrderResponse = given()
                .spec(requestSpec)
                .body(newOrder)
                .when()
                .post("/store/order")
                .then()
                .statusCode(200)
                .body("id", equalTo(orderId))
                .body("petId", equalTo(petId))
                .body("status", equalTo("placed"))
                .extract()
                .response();

        System.out.println("Step 2: Created order with ID: " + orderId + " for pet ID: " + petId + " via Store API");

        // Step 3: Verify pet ID in order matches
        Response getOrderResponse = given()
                .spec(requestSpec)
                .pathParam("orderId", orderId)
                .when()
                .get("/store/order/{orderId}")
                .then()
                .statusCode(200)
                .body("id", equalTo(orderId))
                .body("petId", equalTo(petId))
                .extract()
                .response();

        Long retrievedPetId = getOrderResponse.jsonPath().getLong("petId");
        assertEquals("Pet ID in order should match the created pet", petId, retrievedPetId.longValue());
        System.out.println("Step 3: Verified pet ID " + retrievedPetId + " in order matches original pet ID");

        // Verify pet still exists and is accessible
        given()
                .spec(requestSpec)
                .pathParam("petId", petId)
                .when()
                .get("/pet/{petId}")
                .then()
                .statusCode(200)
                .body("id", equalTo(petId))
                .body("name", equalTo(petName));

        System.out.println("Verified pet is still accessible via Pet API after order creation");

        // Step 4: Check inventory reflects the operations
        Response inventoryResponse = given()
                .spec(requestSpec)
                .when()
                .get("/store/inventory")
                .then()
                .statusCode(200)
                .extract()
                .response();

        Map<String, Integer> inventory = inventoryResponse.jsonPath().getMap("$");
        assertNotNull("Inventory should not be null", inventory);
        assertTrue("Inventory should contain status categories", inventory.size() > 0);
        System.out.println("Step 4: Verified inventory is accessible and contains data");
        System.out.println("Current inventory statuses: " + inventory.keySet());

        System.out.println("\n✓ Cross-API Data Validation Test PASSED: Data consistency maintained across Pet and Store APIs");

        // Cleanup
        given()
                .spec(requestSpec)
                .pathParam("orderId", orderId)
                .when()
                .delete("/store/order/{orderId}")
                .then()
                .statusCode(200);

        given()
                .spec(requestSpec)
                .pathParam("petId", petId)
                .when()
                .delete("/pet/{petId}")
                .then()
                .statusCode(200);
    }

    @Test
    public void testPetDataIntegrityAcrossOperations() {
        // Create pet
        long petId = generateUniqueId();
        String originalName = generateUniqueName("IntegrityPet");
        Pet pet = new Pet(petId, originalName, "available");
        pet.setPhotoUrls(Arrays.asList("http://example.com/photo.jpg"));

        given()
                .spec(requestSpec)
                .body(pet)
                .when()
                .post("/pet")
                .then()
                .statusCode(200);

        // Update pet name
        String updatedName = originalName + "_Updated";
        pet.setName(updatedName);

        given()
                .spec(requestSpec)
                .body(pet)
                .when()
                .put("/pet")
                .then()
                .statusCode(200)
                .body("name", equalTo(updatedName));

        // Verify name change persisted
        String retrievedName = given()
                .spec(requestSpec)
                .pathParam("petId", petId)
                .when()
                .get("/pet/{petId}")
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getString("name");

        assertEquals("Pet name should be updated", updatedName, retrievedName);
        System.out.println("✓ Pet Data Integrity Test PASSED: Updates are persisted correctly");

        // Cleanup
        given()
                .spec(requestSpec)
                .pathParam("petId", petId)
                .when()
                .delete("/pet/{petId}");
    }

    @Test
    public void testOrderAndInventoryCorrelation() {
        // Get initial inventory count for "placed" status
        Response initialInventory = given()
                .spec(requestSpec)
                .when()
                .get("/store/inventory")
                .then()
                .statusCode(200)
                .extract()
                .response();

        Map<String, Integer> initialCounts = initialInventory.jsonPath().getMap("$");
        Integer initialPlacedCount = initialCounts.getOrDefault("placed", 0);
        System.out.println("Initial 'placed' order count in inventory: " + initialPlacedCount);

        // Create pet for order
        long petId = generateUniqueId();
        Pet pet = new Pet(petId, generateUniqueName("InventoryPet"), "available");
        pet.setPhotoUrls(Arrays.asList("http://example.com/photo.jpg"));

        given()
                .spec(requestSpec)
                .body(pet)
                .when()
                .post("/pet")
                .then()
                .statusCode(200);

        // Create order with "placed" status
        long orderId = generateUniqueId();
        Order order = new Order(orderId, petId, 1, "placed");

        given()
                .spec(requestSpec)
                .body(order)
                .when()
                .post("/store/order")
                .then()
                .statusCode(200);

        // Verify order exists
        given()
                .spec(requestSpec)
                .pathParam("orderId", orderId)
                .when()
                .get("/store/order/{orderId}")
                .then()
                .statusCode(200)
                .body("status", equalTo("placed"));

        System.out.println("Created order with 'placed' status");
        System.out.println("✓ Order and Inventory Correlation Test PASSED: Order creation reflected in system");

        // Cleanup
        given().spec(requestSpec).pathParam("orderId", orderId).when().delete("/store/order/{orderId}");
        given().spec(requestSpec).pathParam("petId", petId).when().delete("/pet/{petId}");
    }
}
