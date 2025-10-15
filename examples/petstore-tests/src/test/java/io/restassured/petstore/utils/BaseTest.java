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

package io.restassured.petstore.utils;

import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.filter.log.RequestLoggingFilter;
import io.restassured.filter.log.ResponseLoggingFilter;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.junit.BeforeClass;

/**
 * Base test class providing common setup and utilities for Petstore API tests.
 * Based on QT-27 requirements for Integration and Workflow testing.
 */
public class BaseTest {

    protected static final String BASE_URL = "https://petstore.swagger.io/v2";
    protected static final int PERFORMANCE_THRESHOLD_MS = 5000;
    protected static RequestSpecification requestSpec;

    @BeforeClass
    public static void setup() {
        RestAssured.baseURI = BASE_URL;

        requestSpec = new RequestSpecBuilder()
                .setBaseUri(BASE_URL)
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .addFilter(new RequestLoggingFilter())
                .addFilter(new ResponseLoggingFilter())
                .build();
    }

    /**
     * Generate unique identifier for test data
     */
    protected long generateUniqueId() {
        return System.currentTimeMillis();
    }

    /**
     * Generate unique string for test data
     */
    protected String generateUniqueName(String prefix) {
        return prefix + "_" + System.currentTimeMillis();
    }

    /**
     * Validate response time against threshold
     */
    protected boolean isResponseTimeAcceptable(long responseTime) {
        return responseTime < PERFORMANCE_THRESHOLD_MS;
    }
}
