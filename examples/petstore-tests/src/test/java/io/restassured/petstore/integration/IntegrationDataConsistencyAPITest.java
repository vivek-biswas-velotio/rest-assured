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

import io.restassured.petstore.models.Pet;
import io.restassured.petstore.utils.BaseTest;
import io.restassured.response.Response;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.Assert.*;

/**
 * Integration Test: Pet Status Consistency Check
 * JIRA: QT-27 - Data Consistency Domain
 *
 * Test Scope: Verify pet status is consistent across search and individual get
 * Test Steps:
 * 1. Create pet with specific status
 * 2. Find pet via status search
 * 3. Get same pet by ID
 * 4. Verify status matches in both responses
 *
 * Expected Result: Pet status consistent across all API responses
 */
public class IntegrationDataConsistencyAPITest extends BaseTest {

    @Test
    public void testPetStatusConsistencyAcrossMultipleAPIs() {
        // Step 1: Create pet with specific status "available"
        long petId = generateUniqueId();
        String petName = generateUniqueName("ConsistencyTestPet");
        String expectedStatus = "available";

        Pet newPet = new Pet();
        newPet.setId(petId);
        newPet.setName(petName);
        newPet.setStatus(expectedStatus);
        newPet.setPhotoUrls(Arrays.asList("http://example.com/photo1.jpg"));

        Response createResponse = given()
                .spec(requestSpec)
                .body(newPet)
                .when()
                .post("/pet")
                .then()
                .statusCode(200)
                .body("id", equalTo(petId))
                .body("name", equalTo(petName))
                .body("status", equalTo(expectedStatus))
                .extract()
                .response();

        System.out.println("Created pet with ID: " + petId + ", Status: " + expectedStatus);

        // Step 2: Find pet via status search
        Response searchResponse = given()
                .spec(requestSpec)
                .queryParam("status", expectedStatus)
                .when()
                .get("/pet/findByStatus")
                .then()
                .statusCode(200)
                .body(".", not(empty()))
                .extract()
                .response();

        List<Pet> petsFromSearch = Arrays.asList(searchResponse.as(Pet[].class));
        Pet foundPetInSearch = petsFromSearch.stream()
                .filter(p -> p.getId().equals(petId))
                .findFirst()
                .orElse(null);

        assertNotNull("Pet should be found in status search results", foundPetInSearch);
        String statusFromSearch = foundPetInSearch.getStatus();
        System.out.println("Pet status from search API: " + statusFromSearch);

        // Step 3: Get same pet by ID
        Response getByIdResponse = given()
                .spec(requestSpec)
                .pathParam("petId", petId)
                .when()
                .get("/pet/{petId}")
                .then()
                .statusCode(200)
                .body("id", equalTo(petId))
                .body("name", equalTo(petName))
                .extract()
                .response();

        String statusFromGetById = getByIdResponse.jsonPath().getString("status");
        System.out.println("Pet status from get by ID API: " + statusFromGetById);

        // Step 4: Verify status matches in both responses
        assertEquals("Pet status should be consistent in search API", expectedStatus, statusFromSearch);
        assertEquals("Pet status should be consistent in get by ID API", expectedStatus, statusFromGetById);
        assertEquals("Pet status should match between search and get by ID APIs", statusFromSearch, statusFromGetById);

        System.out.println("✓ Data Consistency Test PASSED: Pet status is consistent across all API responses");

        // Cleanup: Delete the test pet
        given()
                .spec(requestSpec)
                .pathParam("petId", petId)
                .when()
                .delete("/pet/{petId}")
                .then()
                .statusCode(200);
    }

    @Test
    public void testPetStatusConsistencyAfterUpdate() {
        // Create pet with "available" status
        long petId = generateUniqueId();
        String petName = generateUniqueName("UpdateConsistencyPet");
        String initialStatus = "available";

        Pet newPet = new Pet();
        newPet.setId(petId);
        newPet.setName(petName);
        newPet.setStatus(initialStatus);
        newPet.setPhotoUrls(Arrays.asList("http://example.com/photo.jpg"));

        given()
                .spec(requestSpec)
                .body(newPet)
                .when()
                .post("/pet")
                .then()
                .statusCode(200);

        // Update pet status to "sold"
        String updatedStatus = "sold";
        newPet.setStatus(updatedStatus);

        given()
                .spec(requestSpec)
                .body(newPet)
                .when()
                .put("/pet")
                .then()
                .statusCode(200)
                .body("status", equalTo(updatedStatus));

        // Verify status in findByStatus
        Response searchResponse = given()
                .spec(requestSpec)
                .queryParam("status", updatedStatus)
                .when()
                .get("/pet/findByStatus")
                .then()
                .statusCode(200)
                .extract()
                .response();

        List<Pet> petsFromSearch = Arrays.asList(searchResponse.as(Pet[].class));
        Pet foundPet = petsFromSearch.stream()
                .filter(p -> p.getId().equals(petId))
                .findFirst()
                .orElse(null);

        assertNotNull("Updated pet should be found in new status search", foundPet);
        assertEquals("Pet status should be updated in search", updatedStatus, foundPet.getStatus());

        // Verify status in getById
        String statusFromGetById = given()
                .spec(requestSpec)
                .pathParam("petId", petId)
                .when()
                .get("/pet/{petId}")
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getString("status");

        assertEquals("Pet status should be updated in get by ID", updatedStatus, statusFromGetById);

        System.out.println("✓ Status Update Consistency Test PASSED: Pet status remains consistent after update");

        // Cleanup
        given()
                .spec(requestSpec)
                .pathParam("petId", petId)
                .when()
                .delete("/pet/{petId}")
                .then()
                .statusCode(200);
    }
}
