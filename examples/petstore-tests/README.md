# Petstore API Test Suite

Comprehensive REST Assured test automation for Petstore API (QT-27) covering integration and workflow test scenarios.

## Overview

This test suite validates the Petstore API with focus on:
- **Integration Testing**: Data consistency, performance, authentication flows, and cross-API validation
- **Workflow Testing**: End-to-end business processes including e-commerce flows, store management, and customer journeys

## Test Coverage

### Integration Tests (4 test classes)

#### 1. Data Consistency (`IntegrationDataConsistencyAPITest`)
- **Test Scope**: Verify pet status consistency across multiple API endpoints
- **Endpoints**: `/pet`, `/pet/findByStatus`, `/pet/{petId}`
- **Test Cases**:
  - Pet status consistency across search and individual get
  - Pet status consistency after update operations

#### 2. Performance (`IntegrationPerformanceAPITest`)
- **Test Scope**: Verify API response times are within acceptable limits (< 5 seconds)
- **Endpoints**: `/pet`, `/store/inventory`, `/user/{username}`, `/user/createWithList`
- **Test Cases**:
  - Key endpoints response time validation
  - Concurrent operations performance testing

#### 3. Authentication Flow (`IntegrationAuthenticationFlowAPITest`)
- **Test Scope**: Complete login/logout cycle with authenticated operations
- **Endpoints**: `/user/login`, `/user/logout`, `/pet`, `/user/createWithList`
- **Test Cases**:
  - Complete authentication lifecycle
  - Invalid credentials handling
  - Multiple authenticated operations

#### 4. Data Validation (`IntegrationDataValidationAPITest`)
- **Test Scope**: Cross-API data consistency validation
- **Endpoints**: `/pet`, `/store/order`, `/store/inventory`
- **Test Cases**:
  - Cross-API data consistency verification
  - Pet data integrity across operations
  - Order and inventory correlation

### Workflow Tests (3 test classes)

#### 1. E-commerce Flow (`WorkflowECommerceAPITest`)
- **Test Scope**: Complete e-commerce purchase process simulation
- **Endpoints**: `/pet/findByStatus`, `/user/createWithList`, `/user/login`, `/store/order`, `/pet/{petId}`, `/user/logout`
- **Test Cases**:
  - Complete purchase workflow (browse → account → login → order → payment → logout)
  - Multiple pet purchase workflow

#### 2. Store Management (`WorkflowStoreManagementAPITest`)
- **Test Scope**: Administrator operations and store management
- **Endpoints**: `/store/inventory`, `/pet`, `/pet/{petId}`, `/store/order`, `/store/order/{orderId}`
- **Test Cases**:
  - Complete store management workflow
  - Bulk pet management operations
  - Order processing workflow

#### 3. Customer Journey (`WorkflowCustomerJourneyAPITest`)
- **Test Scope**: Customer adoption journey from search to completion
- **Endpoints**: `/pet/findByStatus`, `/pet/{petId}`, `/user/createWithList`, `/store/order`
- **Test Cases**:
  - Complete customer adoption journey
  - Search with multiple criteria
  - Pet details viewing before adoption

## Project Structure

```
petstore-tests/
├── pom.xml                                 # Maven configuration
├── README.md                               # This file
└── src/test/java/io/restassured/petstore/
    ├── integration/                        # Integration tests
    │   ├── IntegrationDataConsistencyAPITest.java
    │   ├── IntegrationPerformanceAPITest.java
    │   ├── IntegrationAuthenticationFlowAPITest.java
    │   └── IntegrationDataValidationAPITest.java
    ├── workflow/                           # Workflow tests
    │   ├── WorkflowECommerceAPITest.java
    │   ├── WorkflowStoreManagementAPITest.java
    │   └── WorkflowCustomerJourneyAPITest.java
    ├── models/                             # Data models
    │   ├── Pet.java
    │   ├── Order.java
    │   └── User.java
    └── utils/                              # Utilities
        └── BaseTest.java
```

## Prerequisites

- Java 8 or higher
- Maven 3.6+
- REST Assured 5.5.6-SNAPSHOT
- JUnit 4.x

## Running Tests

### Run all tests
```bash
mvn clean test
```

### Run specific test class
```bash
mvn test -Dtest=IntegrationDataConsistencyAPITest
```

### Run specific test method
```bash
mvn test -Dtest=IntegrationDataConsistencyAPITest#testPetStatusConsistencyAcrossMultipleAPIs
```

### Run integration tests only
```bash
mvn test -Dtest=Integration*
```

### Run workflow tests only
```bash
mvn test -Dtest=Workflow*
```

## Configuration

### Base URL
Default: `https://petstore.swagger.io/v2`

To change the base URL, modify `BaseTest.java`:
```java
protected static final String BASE_URL = "https://your-api-url.com";
```

### Performance Threshold
Default: 5000ms (5 seconds)

To adjust the threshold, modify `BaseTest.java`:
```java
protected static final int PERFORMANCE_THRESHOLD_MS = 5000;
```

## Test Execution Results

Expected output includes:
- Detailed test execution logs
- Response times for performance tests
- Data consistency verification results
- Workflow step-by-step execution logs
- Summary of test outcomes

## Key Features

### Data Models (POJO)
- **Pet**: Represents pet entity with category, tags, and status
- **Order**: Represents store orders with pet association
- **User**: Represents customer/user accounts

### Base Test Configuration
- Centralized API endpoint configuration
- Request/Response logging
- Common utility methods for test data generation
- Performance threshold validation

### Test Patterns
- Given-When-Then structure using REST Assured
- Proper test data cleanup after each test
- Comprehensive assertions and validations
- Detailed console logging for debugging

## API Endpoints Covered

| HTTP Method | Endpoint | Description |
|-------------|----------|-------------|
| POST | `/pet` | Create new pet |
| PUT | `/pet` | Update existing pet |
| GET | `/pet/{petId}` | Get pet by ID |
| DELETE | `/pet/{petId}` | Delete pet |
| GET | `/pet/findByStatus` | Find pets by status |
| GET | `/store/inventory` | Get store inventory |
| POST | `/store/order` | Create order |
| GET | `/store/order/{orderId}` | Get order by ID |
| DELETE | `/store/order/{orderId}` | Delete order |
| POST | `/user/createWithList` | Create users from list |
| GET | `/user/{username}` | Get user by username |
| DELETE | `/user/{username}` | Delete user |
| GET | `/user/login` | User login |
| GET | `/user/logout` | User logout |

## JIRA Reference

**Ticket**: QT-27 - Pet Store E2E Tests
**Test Categories**: Integration, Workflow, Performance, Data Consistency

## CI/CD Integration

This test suite is designed for seamless CI/CD integration:

```yaml
# Example GitHub Actions workflow
- name: Run API Tests
  run: mvn clean test

- name: Generate Test Report
  if: always()
  uses: actions/upload-artifact@v2
  with:
    name: test-results
    path: target/surefire-reports/
```

## Maintenance

### Adding New Tests
1. Create test class in appropriate package (`integration` or `workflow`)
2. Extend `BaseTest` class
3. Use existing model classes for request/response mapping
4. Follow existing naming conventions: `{Module}{SubModule}APITest.java`
5. Include proper cleanup in test teardown

### Updating Models
Model classes are located in `io.restassured.petstore.models` package:
- Update POJO fields as per API schema changes
- Maintain Jackson annotations for JSON serialization
- Keep constructors and getters/setters updated

## Troubleshooting

### Common Issues

**Issue**: Tests fail with connection timeout
**Solution**: Check API availability at `https://petstore.swagger.io/v2` and adjust timeout settings if needed

**Issue**: Pet/Order/User already exists errors
**Solution**: Ensure unique ID generation using `generateUniqueId()` method in BaseTest

**Issue**: Performance tests fail
**Solution**: Adjust `PERFORMANCE_THRESHOLD_MS` if network latency is high

## Contributors

Generated by API Test Automation Suite Generator
Based on JIRA ticket QT-27 requirements

## License

Apache License 2.0 - See parent project LICENSE file
