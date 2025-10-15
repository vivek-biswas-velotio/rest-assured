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
 * Workflow Test: Customer Pet Search and Adoption
 * JIRA: QT-27 - Customer Journey Workflow
 *
 * Test Scope: Test customer journey from search to adoption
 * Test Steps:
 * 1. Customer searches for pets by criteria
 * 2. Customer views pet details
 * 3. Customer creates account
 * 4. Customer initiates adoption process
 * 5. Customer completes adoption
 * 6. System updates all related data
 *
 * Expected Result: Customer successfully adopts pet, all systems updated
 */
public class WorkflowCustomerJourneyAPITest extends BaseTest {

    @Test
    public void testCompleteCustomerAdoptionJourney() {
        System.out.println("=== Starting Complete Customer Adoption Journey ===\n");

        // Step 1: Customer searches for pets by criteria (status: available)
        System.out.println("Step 1: Customer searches for available pets");
        Response searchResponse = given()
                .spec(requestSpec)
                .queryParam("status", "available")
                .when()
                .get("/pet/findByStatus")
                .then()
                .statusCode(200)
                .body(".", not(empty()))
                .extract()
                .response();

        List<Pet> availablePets = Arrays.asList(searchResponse.as(Pet[].class));
        assertTrue("Should find available pets", availablePets.size() > 0);
        System.out.println("Found " + availablePets.size() + " available pets for adoption");

        // Select or create a pet for adoption
        Pet selectedPet;
        long selectedPetId;

        if (availablePets.size() > 0 && availablePets.get(0).getId() != null) {
            selectedPet = availablePets.get(0);
            selectedPetId = selectedPet.getId();
            System.out.println("Customer interested in existing pet: ID=" + selectedPetId);
        } else {
            // Create a pet for this test
            selectedPetId = generateUniqueId();
            selectedPet = new Pet();
            selectedPet.setId(selectedPetId);
            selectedPet.setName(generateUniqueName("AdoptionPet"));
            selectedPet.setStatus("available");
            selectedPet.setPhotoUrls(Arrays.asList("http://example.com/adoption_pet.jpg"));

            given()
                    .spec(requestSpec)
                    .body(selectedPet)
                    .when()
                    .post("/pet")
                    .then()
                    .statusCode(200);

            System.out.println("Created new pet for adoption: ID=" + selectedPetId);
        }

        // Step 2: Customer views pet details
        System.out.println("\nStep 2: Customer views pet details");
        Response petDetailsResponse = given()
                .spec(requestSpec)
                .pathParam("petId", selectedPetId)
                .when()
                .get("/pet/{petId}")
                .then()
                .statusCode(200)
                .body("id", equalTo(selectedPetId))
                .body("status", equalTo("available"))
                .extract()
                .response();

        String petName = petDetailsResponse.jsonPath().getString("name");
        String petStatus = petDetailsResponse.jsonPath().getString("status");
        System.out.println("Pet Details - Name: " + petName + ", Status: " + petStatus);
        System.out.println("Customer reviewed pet details and decided to adopt");

        // Step 3: Customer creates account
        System.out.println("\nStep 3: Customer creates account");
        String customerUsername = generateUniqueName("adopter");
        String customerEmail = "adopter@example.com";

        User customer = new User();
        customer.setId(generateUniqueId());
        customer.setUsername(customerUsername);
        customer.setFirstName("Jane");
        customer.setLastName("Smith");
        customer.setEmail(customerEmail);
        customer.setPassword("adopt123");
        customer.setPhone("9876543210");

        given()
                .spec(requestSpec)
                .body(Arrays.asList(customer))
                .when()
                .post("/user/createWithList")
                .then()
                .statusCode(200);

        System.out.println("Customer account created: " + customerUsername);

        // Verify customer account
        given()
                .spec(requestSpec)
                .pathParam("username", customerUsername)
                .when()
                .get("/user/{username}")
                .then()
                .statusCode(200)
                .body("username", equalTo(customerUsername))
                .body("email", equalTo(customerEmail));

        // Step 4: Customer initiates adoption process (creates order)
        System.out.println("\nStep 4: Customer initiates adoption process");
        long adoptionOrderId = generateUniqueId();
        Order adoptionOrder = new Order();
        adoptionOrder.setId(adoptionOrderId);
        adoptionOrder.setPetId(selectedPetId);
        adoptionOrder.setQuantity(1);
        adoptionOrder.setStatus("placed");
        adoptionOrder.setComplete(false);

        Response orderResponse = given()
                .spec(requestSpec)
                .body(adoptionOrder)
                .when()
                .post("/store/order")
                .then()
                .statusCode(200)
                .body("id", equalTo(adoptionOrderId))
                .body("petId", equalTo(selectedPetId))
                .body("status", equalTo("placed"))
                .extract()
                .response();

        System.out.println("Adoption order created: ID=" + adoptionOrderId);

        // Step 5: Customer completes adoption
        System.out.println("\nStep 5: Customer completes adoption");

        // Verify order exists
        given()
                .spec(requestSpec)
                .pathParam("orderId", adoptionOrderId)
                .when()
                .get("/store/order/{orderId}")
                .then()
                .statusCode(200)
                .body("id", equalTo(adoptionOrderId))
                .body("petId", equalTo(selectedPetId));

        System.out.println("Adoption order verified and processed");

        // Step 6: System updates all related data
        System.out.println("\nStep 6: System updates all related data");

        // Update pet status to "sold" (adopted)
        selectedPet.setStatus("sold");
        given()
                .spec(requestSpec)
                .body(selectedPet)
                .when()
                .put("/pet")
                .then()
                .statusCode(200)
                .body("status", equalTo("sold"));

        System.out.println("Pet status updated to 'sold' (adopted)");

        // Verify all systems are updated
        System.out.println("\nVerifying all systems updated...");

        // Verify pet status
        String updatedPetStatus = given()
                .spec(requestSpec)
                .pathParam("petId", selectedPetId)
                .when()
                .get("/pet/{petId}")
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getString("status");

        assertEquals("Pet should be marked as sold/adopted", "sold", updatedPetStatus);

        // Verify order still exists
        given()
                .spec(requestSpec)
                .pathParam("orderId", adoptionOrderId)
                .when()
                .get("/store/order/{orderId}")
                .then()
                .statusCode(200)
                .body("petId", equalTo(selectedPetId));

        // Verify customer account still active
        given()
                .spec(requestSpec)
                .pathParam("username", customerUsername)
                .when()
                .get("/user/{username}")
                .then()
                .statusCode(200)
                .body("username", equalTo(customerUsername));

        System.out.println("All systems verified and updated successfully");

        System.out.println("\n✓ Complete Customer Adoption Journey Test PASSED");
        System.out.println("Summary: Customer " + customerUsername + " successfully adopted pet " +
                selectedPetId + " via order " + adoptionOrderId);

        // Cleanup
        given().spec(requestSpec).pathParam("orderId", adoptionOrderId).when().delete("/store/order/{orderId}");
        given().spec(requestSpec).pathParam("petId", selectedPetId).when().delete("/pet/{petId}");
        given().spec(requestSpec).pathParam("username", customerUsername).when().delete("/user/{username}");
    }

    @Test
    public void testCustomerSearchWithMultipleCriteria() {
        System.out.println("=== Testing Customer Search with Multiple Criteria ===\n");

        // Create pets with different statuses
        long availablePetId = generateUniqueId();
        long pendingPetId = generateUniqueId() + 1;
        long soldPetId = generateUniqueId() + 2;

        Pet availablePet = new Pet(availablePetId, generateUniqueName("AvailablePet"), "available");
        availablePet.setPhotoUrls(Arrays.asList("http://example.com/available.jpg"));

        Pet pendingPet = new Pet(pendingPetId, generateUniqueName("PendingPet"), "pending");
        pendingPet.setPhotoUrls(Arrays.asList("http://example.com/pending.jpg"));

        Pet soldPet = new Pet(soldPetId, generateUniqueName("SoldPet"), "sold");
        soldPet.setPhotoUrls(Arrays.asList("http://example.com/sold.jpg"));

        // Create all pets
        given().spec(requestSpec).body(availablePet).when().post("/pet").then().statusCode(200);
        given().spec(requestSpec).body(pendingPet).when().post("/pet").then().statusCode(200);
        given().spec(requestSpec).body(soldPet).when().post("/pet").then().statusCode(200);

        System.out.println("Created test pets with different statuses");

        // Search for available pets
        Response availableSearch = given()
                .spec(requestSpec)
                .queryParam("status", "available")
                .when()
                .get("/pet/findByStatus")
                .then()
                .statusCode(200)
                .extract()
                .response();

        List<Pet> availablePets = Arrays.asList(availableSearch.as(Pet[].class));
        boolean foundAvailable = availablePets.stream().anyMatch(p -> p.getId().equals(availablePetId));
        assertTrue("Should find the available pet", foundAvailable);
        System.out.println("Found available pet in search results");

        // Search for pending pets
        Response pendingSearch = given()
                .spec(requestSpec)
                .queryParam("status", "pending")
                .when()
                .get("/pet/findByStatus")
                .then()
                .statusCode(200)
                .extract()
                .response();

        List<Pet> pendingPets = Arrays.asList(pendingSearch.as(Pet[].class));
        boolean foundPending = pendingPets.stream().anyMatch(p -> p.getId().equals(pendingPetId));
        assertTrue("Should find the pending pet", foundPending);
        System.out.println("Found pending pet in search results");

        // Search for sold pets
        Response soldSearch = given()
                .spec(requestSpec)
                .queryParam("status", "sold")
                .when()
                .get("/pet/findByStatus")
                .then()
                .statusCode(200)
                .extract()
                .response();

        List<Pet> soldPets = Arrays.asList(soldSearch.as(Pet[].class));
        boolean foundSold = soldPets.stream().anyMatch(p -> p.getId().equals(soldPetId));
        assertTrue("Should find the sold pet", foundSold);
        System.out.println("Found sold pet in search results");

        System.out.println("✓ Multiple Criteria Search Test PASSED");

        // Cleanup
        given().spec(requestSpec).pathParam("petId", availablePetId).when().delete("/pet/{petId}");
        given().spec(requestSpec).pathParam("petId", pendingPetId).when().delete("/pet/{petId}");
        given().spec(requestSpec).pathParam("petId", soldPetId).when().delete("/pet/{petId}");
    }

    @Test
    public void testCustomerViewPetDetailsBeforeAdoption() {
        System.out.println("=== Testing Customer Views Pet Details ===\n");

        // Create a detailed pet
        long petId = generateUniqueId();
        String petName = generateUniqueName("DetailedPet");
        Pet pet = new Pet(petId, petName, "available");
        pet.setPhotoUrls(Arrays.asList(
                "http://example.com/photo1.jpg",
                "http://example.com/photo2.jpg"
        ));

        Pet.Category category = new Pet.Category(1L, "Dogs");
        pet.setCategory(category);

        Pet.Tag tag1 = new Pet.Tag(1L, "friendly");
        Pet.Tag tag2 = new Pet.Tag(2L, "house-trained");
        pet.setTags(Arrays.asList(tag1, tag2));

        // Create pet
        given()
                .spec(requestSpec)
                .body(pet)
                .when()
                .post("/pet")
                .then()
                .statusCode(200);

        System.out.println("Created detailed pet profile");

        // Customer views pet details
        Response detailsResponse = given()
                .spec(requestSpec)
                .pathParam("petId", petId)
                .when()
                .get("/pet/{petId}")
                .then()
                .statusCode(200)
                .body("id", equalTo(petId))
                .body("name", equalTo(petName))
                .body("status", equalTo("available"))
                .body("category.name", equalTo("Dogs"))
                .extract()
                .response();

        System.out.println("Customer viewed pet details:");
        System.out.println("  - Name: " + detailsResponse.jsonPath().getString("name"));
        System.out.println("  - Status: " + detailsResponse.jsonPath().getString("status"));
        System.out.println("  - Category: " + detailsResponse.jsonPath().getString("category.name"));

        System.out.println("✓ Pet Details View Test PASSED");

        // Cleanup
        given().spec(requestSpec).pathParam("petId", petId).when().delete("/pet/{petId}");
    }
}
