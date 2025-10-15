# Petstore API Test Execution Guide

## Quick Start

### Prerequisites Check
```bash
java -version  # Should be 1.8 or higher
mvn -version   # Should be 3.6 or higher
```

### Navigate to Test Module
```bash
cd examples/petstore-tests
```

### Run All Tests
```bash
mvn clean test
```

## Test Execution Options

### 1. Run by Test Category

#### Integration Tests Only
```bash
mvn test -Dtest=Integration*
```

#### Workflow Tests Only
```bash
mvn test -Dtest=Workflow*
```

### 2. Run Individual Test Classes

#### Data Consistency Tests
```bash
mvn test -Dtest=IntegrationDataConsistencyAPITest
```

#### Performance Tests
```bash
mvn test -Dtest=IntegrationPerformanceAPITest
```

#### Authentication Flow Tests
```bash
mvn test -Dtest=IntegrationAuthenticationFlowAPITest
```

#### Data Validation Tests
```bash
mvn test -Dtest=IntegrationDataValidationAPITest
```

#### E-commerce Workflow Tests
```bash
mvn test -Dtest=WorkflowECommerceAPITest
```

#### Store Management Workflow Tests
```bash
mvn test -Dtest=WorkflowStoreManagementAPITest
```

#### Customer Journey Workflow Tests
```bash
mvn test -Dtest=WorkflowCustomerJourneyAPITest
```

### 3. Run Specific Test Methods

#### Example: Run single test method
```bash
mvn test -Dtest=IntegrationDataConsistencyAPITest#testPetStatusConsistencyAcrossMultipleAPIs
```

#### Example: Run multiple test methods
```bash
mvn test -Dtest=IntegrationDataConsistencyAPITest#testPetStatusConsistencyAcrossMultipleAPIs,testPetStatusConsistencyAfterUpdate
```

### 4. Run with Custom Configuration

#### Skip Tests
```bash
mvn clean install -DskipTests
```

#### Run with Specific Maven Profile
```bash
mvn test -P integration
```

#### Run with Parallel Execution
```bash
mvn test -Dparallel=methods -DthreadCount=4
```

## Test Reports

### Surefire Reports Location
```
target/surefire-reports/
├── TEST-*.xml                    # XML reports
├── *.txt                         # Text reports
└── index.html                    # HTML report (if configured)
```

### View Test Results
```bash
# Open HTML report (if maven-surefire-report-plugin is configured)
open target/site/surefire-report.html

# View text report
cat target/surefire-reports/*.txt
```

## Test Execution Flow

### Integration Tests Execution Order

1. **IntegrationDataConsistencyAPITest** (2 tests)
   - Pet status consistency across APIs
   - Pet status consistency after update

2. **IntegrationPerformanceAPITest** (2 tests)
   - Key endpoints response time validation
   - Concurrent operations performance

3. **IntegrationAuthenticationFlowAPITest** (3 tests)
   - Complete authentication lifecycle
   - Invalid credentials handling
   - Multiple authenticated operations

4. **IntegrationDataValidationAPITest** (3 tests)
   - Cross-API data consistency
   - Pet data integrity
   - Order and inventory correlation

### Workflow Tests Execution Order

1. **WorkflowECommerceAPITest** (2 tests)
   - Complete purchase workflow
   - Multiple pet purchase workflow

2. **WorkflowStoreManagementAPITest** (3 tests)
   - Complete store management workflow
   - Bulk pet management operations
   - Order processing workflow

3. **WorkflowCustomerJourneyAPITest** (3 tests)
   - Complete customer adoption journey
   - Search with multiple criteria
   - Pet details viewing

## Expected Test Duration

| Test Suite | Estimated Time |
|------------|---------------|
| All Tests | ~2-3 minutes |
| Integration Tests | ~1-2 minutes |
| Workflow Tests | ~1-2 minutes |
| Single Test Class | ~15-30 seconds |

*Note: Actual times may vary based on network latency and API response times*

## Test Output Examples

### Successful Test Output
```
[INFO] -------------------------------------------------------
[INFO]  T E S T S
[INFO] -------------------------------------------------------
[INFO] Running io.restassured.petstore.integration.IntegrationDataConsistencyAPITest
=== Starting Test: Pet Status Consistency ===
Created pet with ID: 1234567890, Status: available
Pet status from search API: available
Pet status from get by ID API: available
✓ Data Consistency Test PASSED: Pet status is consistent across all API responses
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0
```

### Failed Test Output
```
[ERROR] testPetStatusConsistencyAcrossMultipleAPIs  Time elapsed: 2.345 s  <<< FAILURE!
java.lang.AssertionError: Pet status should be consistent
Expected: available
Actual: pending
```

## Debugging Tests

### Enable Detailed Logging
```bash
mvn test -X  # Debug mode
mvn test -e  # Show errors
```

### Run Single Test with Logging
```bash
mvn test -Dtest=IntegrationDataConsistencyAPITest -X
```

### Check REST Assured Logs
The test suite includes request/response logging by default via:
- `RequestLoggingFilter`
- `ResponseLoggingFilter`

## Troubleshooting

### Issue: Connection Timeout
**Error**: `java.net.SocketTimeoutException: Read timed out`

**Solution**:
```bash
# Increase timeout in BaseTest.java or use system property
mvn test -Dhttp.socket.timeout=30000
```

### Issue: API Rate Limiting
**Error**: `429 Too Many Requests`

**Solution**:
```bash
# Add delay between tests or run sequentially
mvn test -DforkCount=1 -DreuseForks=false
```

### Issue: Pet Already Exists
**Error**: `Pet with ID already exists`

**Solution**: Tests use unique IDs generated from `System.currentTimeMillis()`. If running tests rapidly, wait a moment and retry.

### Issue: Maven Build Failure
**Error**: `Failed to execute goal org.apache.maven.plugins:maven-compiler-plugin`

**Solution**:
```bash
# Clean and rebuild
mvn clean install -DskipTests
mvn test
```

## CI/CD Integration Examples

### GitHub Actions
```yaml
name: API Tests

on: [push, pull_request]

jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v2
      - name: Set up JDK 8
        uses: actions/setup-java@v2
        with:
          java-version: '8'
          distribution: 'adopt'
      - name: Run Petstore API Tests
        run: |
          cd examples/petstore-tests
          mvn clean test
      - name: Upload Test Reports
        if: always()
        uses: actions/upload-artifact@v2
        with:
          name: test-reports
          path: examples/petstore-tests/target/surefire-reports/
```

### Jenkins Pipeline
```groovy
pipeline {
    agent any
    stages {
        stage('Test') {
            steps {
                dir('examples/petstore-tests') {
                    sh 'mvn clean test'
                }
            }
        }
        stage('Publish Reports') {
            steps {
                junit 'examples/petstore-tests/target/surefire-reports/*.xml'
            }
        }
    }
}
```

### GitLab CI
```yaml
test:
  stage: test
  script:
    - cd examples/petstore-tests
    - mvn clean test
  artifacts:
    when: always
    reports:
      junit: examples/petstore-tests/target/surefire-reports/TEST-*.xml
```

## Performance Monitoring

### Track Test Execution Time
```bash
mvn test | grep "Time elapsed"
```

### Generate Performance Report
```bash
mvn surefire-report:report
open target/site/surefire-report.html
```

## Best Practices

1. **Always run clean before test**: `mvn clean test`
2. **Check API availability**: Ensure `https://petstore.swagger.io/v2` is accessible
3. **Run integration tests before workflow tests**: Integration tests are faster
4. **Monitor performance tests**: Adjust threshold if consistent failures occur
5. **Review logs**: Check test output for detailed execution information
6. **Cleanup**: Tests include automatic cleanup, but verify if needed

## Support and Resources

- **JIRA Ticket**: QT-27
- **API Documentation**: https://petstore.swagger.io/
- **REST Assured Docs**: https://rest-assured.io/
- **Maven Surefire Plugin**: https://maven.apache.org/surefire/maven-surefire-plugin/

## Test Coverage Summary

- **Total Test Classes**: 7
- **Total Test Methods**: 18
- **Integration Tests**: 10 test methods
- **Workflow Tests**: 8 test methods
- **Endpoints Covered**: 14 unique endpoints
- **HTTP Methods**: GET, POST, PUT, DELETE
