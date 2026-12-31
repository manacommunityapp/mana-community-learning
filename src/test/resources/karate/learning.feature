Feature: Learning / Community Academy microservice API contract checks

  Background:
    * url baseUrl

  Scenario: Unauthenticated academy calls fail 401/403 and authenticated users list categories and enrollments
    * configure headers = null
    Given path '/api/v1/academy/categories'
    When method GET
    Then match [401, 403] contains responseStatus

    Given path '/api/v1/academy/categories'
    And header Authorization = 'Bearer ' + residentToken
    When method GET
    Then status 200

    Given path '/api/v1/academy/enrollments/user/101'
    And header Authorization = 'Bearer ' + residentToken
    When method GET
    Then status 200

    Given path '/api/v1/academy/admin/dashboard-summary'
    And header Authorization = 'Bearer ' + adminToken
    When method GET
    Then status 200
