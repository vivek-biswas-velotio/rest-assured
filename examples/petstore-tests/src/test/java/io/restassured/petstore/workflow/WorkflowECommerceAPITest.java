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
import io.restassured.petstore.models.User;
import io.restassured.petstore.utils.BaseTest;
import io.restassured.response.Response;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.Assert.*;

/**
 * Workflow Test: Complete E-commerce Flow
 * JIRA: QT-27 - Business Process Workflow
 *
 * Test Scope: Simulate complete e-commerce pet purchase process
 * Test Steps:
 * 1. Browse available pets
 * 2. Create customer account
 * 3. Login as customer
 * 4. Add pet to cart (create order)
 * 5. Update inventory
 * 6. Process payment simulation
 * 7. Update pet status
 * 8. Logout customer
 *
 * Expected Result: Complete purchase process succeeds
 */
public class WorkflowECommerceAPITest extends BaseTest {

    @Test
    public void testCompleteEcommercePurchaseWorkflow() {
        System.out.println("=== Starting Complete E-commerce Purchase Workflow ===\n");

        // Step 1: Browse available pets
        System.out.println("Step 1: Browse available pets");
        Response browseResponse = given()
                .spec(requestSpec)
                .queryParam("status", "available")
                .when()
                .get("/pet/findByStatus")
                .then()
                .statusCode(200)
                .body(".", not(empty()))
                .extract()
                .response();

        List<Pet> availablePets = Arrays.asList(browseResponse.as(Pet[].class));
        assertTrue("Should have available pets to browse", availablePets.size() > 0);
        System.out.println("Found " + availablePets.size() + " available pets");

        // Select a pet or create one if none available
        Pet selectedPet;
        if (availablePets.size() > 0 && availablePets.get(0).getId() != null) {
            selectedPet = availablePets.get(0);
            System.out.println("Selected existing pet with ID: " + selectedPet.getId());
        } else {
            // Create a new pet for purchase
            long newPetId = generateUniqueId();
            selectedPet = new Pet();
            selectedPet.setId(newPetId);
            selectedPet.setName(generateUniqueName("EcommercePet"));
            selectedPet.setStatus("available");
            selectedPet.setPhotoUrls(Arrays.asList("http://example.com/pet.jpg"));

            given()
                    .spec(requestSpec)
                    .body(selectedPet)
                    .when()
                    .post("/pet")
                    .then()
                    .statusCode(200);

            System.out.println("Created new pet with ID: " + newPetId + " for purchase");
        }

        long selectedPetId = selectedPet.getId();

        // Step 2: Create customer account
        System.out.println("\nStep 2: Create customer account");
        String customerUsername = generateUniqueName("customer");
        String customerPassword = "secure123";

        User customer = new User();
        customer.setId(generateUniqueId());
        customer.setUsername(customerUsername);
        customer.setFirstName("John");
        customer.setLastName("Doe");
        customer.setEmail("john.doe@example.com");
        customer.setPassword(customerPassword);
        customer.setPhone("1234567890");

        given()
                .spec(requestSpec)
                .body(Arrays.asList(customer))
                .when()
                .post("/user/createWithList")
                .then()
                .statusCode(200);

        System.out.println("Created customer account: " + customerUsername);

        // Step 3: Login as customer
        System.out.println("\nStep 3: Login as customer");
        Response loginResponse = given()
                .spec(requestSpec)
                .queryParam("username", customerUsername)
                .queryParam("password", customerPassword)
                .when()
                .get("/user/login")
                .then()
                .statusCode(200)
                .body("message", containsString("logged in user session"))
                .extract()
                .response();

        System.out.println("Customer logged in successfully");

        // Step 4: Add pet to cart (create order)
        System.out.println("\nStep 4: Add pet to cart (create order)");
        long orderId = generateUniqueId();
        Order order = new Order();
        order.setId(orderId);
        order.setPetId(selectedPetId);
        order.setQuantity(1);
        order.setStatus("placed");
        order.setComplete(false);

        Response createOrderResponse = given()
                .spec(requestSpec)
                .body(order)
                .when()
                .post("/store/order")
                .then()
                .statusCode(200)
                .body("id", equalTo(orderId))
                .body("petId", equalTo(selectedPetId))
                .body("status", equalTo("placed"))
                .extract()
                .response();

        System.out.println("Order created with ID: " + orderId + " for pet ID: " + selectedPetId);

        // Step 5: Verify inventory (simulating inventory check)
        System.out.println("\nStep 5: Check inventory");
        Response inventoryResponse = given()
                .spec(requestSpec)
                .when()
                .get("/store/inventory")
                .then()
                .statusCode(200)
                .extract()
                .response();

        System.out.println("Inventory checked successfully");

        // Step 6: Process payment simulation (verify order exists)
        System.out.println("\nStep 6: Process payment simulation");
        Response orderVerification = given()
                .spec(requestSpec)
                .pathParam("orderId", orderId)
                .when()
                .get("/store/order/{orderId}")
                .then()
                .statusCode(200)
                .body("id", equalTo(orderId))
                .body("status", equalTo("placed"))
                .extract()
                .response();

        System.out.println("Payment processed (order verified) for order ID: " + orderId);

        // Step 7: Update pet status to "sold"
        System.out.println("\nStep 7: Update pet status to sold");
        selectedPet.setStatus("sold");
        Response updatePetResponse = given()
                .spec(requestSpec)
                .body(selectedPet)
                .when()
                .put("/pet")
                .then()
                .statusCode(200)
                .body("status", equalTo("sold"))
                .extract()
                .response();

        System.out.println("Pet status updated to 'sold'");

        // Verify pet status change
        given()
                .spec(requestSpec)
                .pathParam("petId", selectedPetId)
                .when()
                .get("/pet/{petId}")
                .then()
                .statusCode(200)
                .body("status", equalTo("sold"));

        // Step 8: Logout customer
        System.out.println("\nStep 8: Logout customer");
        given()
                .spec(requestSpec)
                .when()
                .get("/user/logout")
                .then()
                .statusCode(200)
                .body("message", equalTo("ok"));

        System.out.println("Customer logged out successfully");

        System.out.println("\n✓ Complete E-commerce Workflow Test PASSED: Purchase process completed successfully");
        System.out.println("Summary: Customer " + customerUsername + " purchased pet " + selectedPetId +
                " with order " + orderId);

        // Cleanup
        given().spec(requestSpec).pathParam("orderId", orderId).when().delete("/store/order/{orderId}");
        given().spec(requestSpec).pathParam("petId", selectedPetId).when().delete("/pet/{petId}");
        given().spec(requestSpec).pathParam("username", customerUsername).when().delete("/user/{username}");
    }

    @Test
    public void testMultiplePetPurchaseWorkflow() {
        System.out.println("=== Testing Multiple Pet Purchase Workflow ===\n");

        // Create customer
        String username = generateUniqueName("multicustomer");
        String password = "pass123";
        User customer = new User(generateUniqueId(), username, "Multi", "Buyer", "multi@example.com", password);

        given()
                .spec(requestSpec)
                .body(Arrays.asList(customer))
                .when()
                .post("/user/createWithList")
                .then()
                .statusCode(200);

        // Login
        given()
                .spec(requestSpec)
                .queryParam("username", username)
                .queryParam("password", password)
                .when()
                .get("/user/login")
                .then()
                .statusCode(200);

        // Create and purchase 3 pets
        long[] petIds = new long[3];
        long[] orderIds = new long[3];

        for (int i = 0; i < 3; i++) {
            // Create pet
            petIds[i] = generateUniqueId() + i;
            Pet pet = new Pet(petIds[i], generateUniqueName("MultiPet") + i, "available");
            pet.setPhotoUrls(Arrays.asList("http://example.com/pet" + i + ".jpg"));

            given()
                    .spec(requestSpec)
                    .body(pet)
                    .when()
                    .post("/pet")
                    .then()
                    .statusCode(200);

            // Create order
            orderIds[i] = generateUniqueId() + (i * 100);
            Order order = new Order(orderIds[i], petIds[i], 1, "placed");

            given()
                    .spec(requestSpec)
                    .body(order)
                    .when()
                    .post("/store/order")
                    .then()
                    .statusCode(200);

            // Update pet status
            pet.setStatus("sold");
            given()
                    .spec(requestSpec)
                    .body(pet)
                    .when()
                    .put("/pet")
                    .then()
                    .statusCode(200);

            System.out.println("Purchased pet " + (i + 1) + " with ID: " + petIds[i]);
        }

        // Logout
        given()
                .spec(requestSpec)
                .when()
                .get("/user/logout")
                .then()
                .statusCode(200);

        System.out.println("✓ Multiple Pet Purchase Workflow Test PASSED: Successfully purchased 3 pets");

        // Cleanup
        for (int i = 0; i < 3; i++) {
            given().spec(requestSpec).pathParam("orderId", orderIds[i]).when().delete("/store/order/{orderId}");
            given().spec(requestSpec).pathParam("petId", petIds[i]).when().delete("/pet/{petId}");
        }
        given().spec(requestSpec).pathParam("username", username).when().delete("/user/{username}");
    }
}
