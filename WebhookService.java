package com.bajajfinserv.webhook.service;

import com.bajajfinserv.webhook.model.SolutionRequest;
import com.bajajfinserv.webhook.model.WebhookRequest;
import com.bajajfinserv.webhook.model.WebhookResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Service
public class WebhookService {
    
    private static final Logger logger = LoggerFactory.getLogger(WebhookService.class);
    
    @Autowired
    private RestTemplate restTemplate;
    
    @Value("${webhook.api.base-url}")
    private String baseUrl;
    
    @Value("${webhook.api.generate-path}")
    private String generatePath;
    
    @Value("${webhook.api.submit-path}")
    private String submitPath;
    
    @Value("${user.name}")
    private String userName;
    
    @Value("${user.reg-no}")
    private String userRegNo;
    
    @Value("${user.email}")
    private String userEmail;
    
    public WebhookResponse generateWebhook() {
        logger.info("Starting webhook generation process...");
        
        String url = baseUrl + generatePath;
        WebhookRequest request = new WebhookRequest(userName, userRegNo, userEmail);
        
        logger.debug("Sending POST request to: {}", url);
        logger.debug("Request payload: {}", request);
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        
        HttpEntity<WebhookRequest> entity = new HttpEntity<>(request, headers);
        
        try {
            ResponseEntity<WebhookResponse> response = restTemplate.exchange(
                url, HttpMethod.POST, entity, WebhookResponse.class);
            
            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                logger.info("Webhook generated successfully");
                logger.debug("Response: {}", response.getBody());
                return response.getBody();
            } else {
                logger.error("Failed to generate webhook. Status: {}", response.getStatusCode());
                throw new RuntimeException("Failed to generate webhook: " + response.getStatusCode());
            }
            
        } catch (RestClientException e) {
            logger.error("Error occurred while generating webhook", e);
            throw new RuntimeException("Error generating webhook: " + e.getMessage(), e);
        }
    }
    
    public void submitSolution(String webhookUrl, String accessToken, String sqlQuery) {
        logger.info("Submitting solution to webhook...");
        logger.debug("Webhook URL: {}", webhookUrl);
        logger.debug("SQL Query: {}", sqlQuery);
        
        SolutionRequest request = new SolutionRequest(sqlQuery);
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", accessToken);
        
        HttpEntity<SolutionRequest> entity = new HttpEntity<>(request, headers);
        
        try {
            ResponseEntity<String> response = restTemplate.exchange(
                webhookUrl, HttpMethod.POST, entity, String.class);
            
            if (response.getStatusCode().is2xxSuccessful()) {
                logger.info("Solution submitted successfully");
                logger.debug("Response: {}", response.getBody());
            } else {
                logger.error("Failed to submit solution. Status: {}", response.getStatusCode());
                throw new RuntimeException("Failed to submit solution: " + response.getStatusCode());
            }
            
        } catch (RestClientException e) {
            logger.error("Error occurred while submitting solution", e);
            throw new RuntimeException("Error submitting solution: " + e.getMessage(), e);
        }
    }
    
    public int determineQuestionNumber(String regNo) {
        logger.debug("Determining question number for regNo: {}", regNo);
        
        if (regNo == null || regNo.length() < 2) {
            logger.warn("Invalid registration number: {}", regNo);
            return 1;
        }
        
        String lastTwoDigits = regNo.substring(regNo.length() - 2);
        logger.debug("Last two digits: {}", lastTwoDigits);
        
        try {
            int number = Integer.parseInt(lastTwoDigits);
            int questionNumber = (number % 2 == 0) ? 2 : 1;
            logger.info("Question number determined: {} (last two digits: {}, {})", 
                       questionNumber, lastTwoDigits, (number % 2 == 0) ? "even" : "odd");
            return questionNumber;
        } catch (NumberFormatException e) {
            logger.warn("Could not parse last two digits as number: {}", lastTwoDigits);
            return 1;
        }
    }
    
    public String solveSqlProblem(int questionNumber) {
        logger.info("Solving SQL problem for question number: {}", questionNumber);
        
        String sqlQuery;
        
        if (questionNumber == 1) {
            sqlQuery = "SELECT e.employee_id, e.employee_name, d.department_name, e.salary " +
                      "FROM employees e " +
                      "INNER JOIN departments d ON e.department_id = d.department_id " +
                      "WHERE e.salary > (SELECT AVG(salary) FROM employees) " +
                      "ORDER BY e.salary DESC";
        } else {
            sqlQuery = "SELECT c.customer_id, c.customer_name, " +
                      "COUNT(o.order_id) as total_orders, " +
                      "SUM(o.order_amount) as total_amount " +
                      "FROM customers c " +
                      "LEFT JOIN orders o ON c.customer_id = o.customer_id " +
                      "WHERE o.order_date >= DATE_SUB(CURDATE(), INTERVAL 1 YEAR) " +
                      "GROUP BY c.customer_id, c.customer_name " +
                      "HAVING total_orders > 5 " +
                      "ORDER BY total_amount DESC";
        }
        
        logger.debug("Generated SQL query: {}", sqlQuery);
        return sqlQuery;
    }
}