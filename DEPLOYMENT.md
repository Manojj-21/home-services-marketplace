# Deployment & Production Guide

## Current Setup (Development)

The application is configured for local development with:
- **H2 In-Memory Database**: Data resets on restart
- **Embedded Tomcat**: Port 8080
- **No Authentication**: Open endpoints
- **Single Instance**: No load balancing

---

## Production Deployment Checklist

### Phase 1: Database Migration

#### 1.1 Switch to PostgreSQL

**Update `pom.xml`**:
```xml
<dependency>
    <groupId>org.postgresql</groupId>
    <artifactId>postgresql</artifactId>
    <scope>runtime</scope>
</dependency>
```

**Update `application.properties`**:
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/marketplace
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect
```

**Create Database**:
```sql
CREATE DATABASE marketplace;
CREATE USER marketplace_user WITH PASSWORD 'secure_password';
GRANT ALL PRIVILEGES ON DATABASE marketplace TO marketplace_user;
```

#### 1.2 Add Flyway for Migrations

**Add dependency**:
```xml
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-core</artifactId>
</dependency>
```

**Create migration**: `src/main/resources/db/migration/V1__initial_schema.sql`
```sql
CREATE TABLE provider (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    service_type VARCHAR(100) NOT NULL,
    available BOOLEAN DEFAULT true
);

CREATE TABLE booking (
    id BIGSERIAL PRIMARY KEY,
    customer_name VARCHAR(255) NOT NULL,
    service_type VARCHAR(100) NOT NULL,
    address TEXT NOT NULL,
    status VARCHAR(50) NOT NULL,
    provider_id BIGINT REFERENCES provider(id),
    provider_name VARCHAR(255),
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    notes TEXT
);

CREATE TABLE booking_event (
    id BIGSERIAL PRIMARY KEY,
    booking_id BIGINT NOT NULL REFERENCES booking(id),
    from_status VARCHAR(50),
    to_status VARCHAR(50) NOT NULL,
    actor VARCHAR(50) NOT NULL,
    reason TEXT,
    timestamp TIMESTAMP NOT NULL
);

CREATE INDEX idx_booking_status ON booking(status);
CREATE INDEX idx_booking_provider ON booking(provider_id);
CREATE INDEX idx_event_booking ON booking_event(booking_id);
```

---

### Phase 2: Security Implementation

#### 2.1 Add Spring Security

**Add dependency**:
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt</artifactId>
    <version>0.9.1</version>
</dependency>
```

#### 2.2 Implement Authentication

**Create User entity and roles**:
- ROLE_CUSTOMER
- ROLE_PROVIDER
- ROLE_ADMIN

**Secure endpoints**:
```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/bookings/**").hasAnyRole("CUSTOMER", "ADMIN")
                .requestMatchers("/api/providers/**").hasAnyRole("PROVIDER", "ADMIN")
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .oauth2Login();
        return http.build();
    }
}
```

---

### Phase 3: Async Processing

#### 3.1 Add Message Queue

**Add RabbitMQ dependency**:
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-amqp</artifactId>
</dependency>
```

**Configure queues**:
```java
@Configuration
public class RabbitConfig {
    @Bean
    public Queue bookingQueue() {
        return new Queue("booking.events", true);
    }
    
    @Bean
    public Queue notificationQueue() {
        return new Queue("notifications", true);
    }
}
```

**Publish events**:
```java
@Service
public class BookingService {
    @Autowired
    private RabbitTemplate rabbitTemplate;
    
    private void logEvent(...) {
        // Save to DB
        eventRepo.save(event);
        
        // Publish to queue for async processing
        rabbitTemplate.convertAndSend("booking.events", event);
    }
}
```

---

### Phase 4: Notification System

#### 4.1 Email Notifications

**Add dependency**:
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-mail</artifactId>
</dependency>
```

**Configure**:
```properties
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=${EMAIL_USERNAME}
spring.mail.password=${EMAIL_PASSWORD}
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
```

**Implement service**:
```java
@Service
public class NotificationService {
    @Autowired
    private JavaMailSender mailSender;
    
    @RabbitListener(queues = "notifications")
    public void sendNotification(BookingEvent event) {
        // Send email based on event type
    }
}
```

#### 4.2 SMS Notifications (Optional)

Use Twilio or AWS SNS for SMS notifications.

---

### Phase 5: Monitoring & Logging

#### 5.1 Add Actuator

**Add dependency**:
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>
```

**Configure**:
```properties
management.endpoints.web.exposure.include=health,metrics,info,prometheus
management.endpoint.health.show-details=always
```

#### 5.2 Add Prometheus & Grafana

**Add dependency**:
```xml
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-registry-prometheus</artifactId>
</dependency>
```

**Metrics to track**:
- Booking creation rate
- Average booking completion time
- Provider rejection rate
- API response times
- Error rates

#### 5.3 Centralized Logging

**Add Logback configuration**: `logback-spring.xml`
```xml
<configuration>
    <appender name="JSON" class="ch.qos.logback.core.ConsoleAppender">
        <encoder class="net.logstash.logback.encoder.LogstashEncoder"/>
    </appender>
    
    <root level="INFO">
        <appender-ref ref="JSON"/>
    </root>
</configuration>
```

**Ship logs to ELK stack** (Elasticsearch, Logstash, Kibana)

---

### Phase 6: Caching

#### 6.1 Add Redis

**Add dependency**:
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-redis</artifactId>
</dependency>
```

**Configure**:
```properties
spring.redis.host=localhost
spring.redis.port=6379
spring.cache.type=redis
```

**Enable caching**:
```java
@Service
public class BookingService {
    @Cacheable(value = "bookings", key = "#id")
    public Booking getBooking(Long id) {
        return bookingRepo.findById(id).orElseThrow();
    }
    
    @CacheEvict(value = "bookings", key = "#booking.id")
    public Booking updateBooking(Booking booking) {
        return bookingRepo.save(booking);
    }
}
```

---

### Phase 7: API Rate Limiting

**Add Bucket4j**:
```xml
<dependency>
    <groupId>com.github.vladimir-bukhtoyarov</groupId>
    <artifactId>bucket4j-core</artifactId>
    <version>7.6.0</version>
</dependency>
```

**Implement rate limiter**:
```java
@Component
public class RateLimitInterceptor implements HandlerInterceptor {
    private final Map<String, Bucket> cache = new ConcurrentHashMap<>();
    
    @Override
    public boolean preHandle(HttpServletRequest request, ...) {
        String key = request.getRemoteAddr();
        Bucket bucket = cache.computeIfAbsent(key, k -> createBucket());
        
        if (bucket.tryConsume(1)) {
            return true;
        }
        throw new RateLimitExceededException();
    }
    
    private Bucket createBucket() {
        return Bucket.builder()
            .addLimit(Bandwidth.classic(100, Refill.intervally(100, Duration.ofMinutes(1))))
            .build();
    }
}
```

---

### Phase 8: Real-Time Updates

#### 8.1 Add WebSocket

**Add dependency**:
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-websocket</artifactId>
</dependency>
```

**Configure**:
```java
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {
    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        config.enableSimpleBroker("/topic");
        config.setApplicationDestinationPrefixes("/app");
    }
    
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws").withSockJS();
    }
}
```

**Broadcast updates**:
```java
@Service
public class BookingService {
    @Autowired
    private SimpMessagingTemplate messagingTemplate;
    
    public Booking updateStatus(...) {
        Booking updated = // update logic
        messagingTemplate.convertAndSend("/topic/bookings/" + updated.getId(), updated);
        return updated;
    }
}
```

---

## Docker Deployment

### Dockerfile
```dockerfile
FROM openjdk:17-jdk-slim
WORKDIR /app
COPY target/home-services-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

### docker-compose.yml
```yaml
version: '3.8'
services:
  app:
    build: .
    ports:
      - "8080:8080"
    environment:
      - SPRING_DATASOURCE_URL=jdbc:postgresql://db:5432/marketplace
      - SPRING_DATASOURCE_USERNAME=marketplace_user
      - SPRING_DATASOURCE_PASSWORD=secure_password
      - SPRING_REDIS_HOST=redis
    depends_on:
      - db
      - redis
  
  db:
    image: postgres:15
    environment:
      - POSTGRES_DB=marketplace
      - POSTGRES_USER=marketplace_user
      - POSTGRES_PASSWORD=secure_password
    volumes:
      - postgres_data:/var/lib/postgresql/data
  
  redis:
    image: redis:7-alpine
    ports:
      - "6379:6379"

volumes:
  postgres_data:
```

**Build and run**:
```bash
mvn clean package
docker-compose up -d
```

---

## Kubernetes Deployment

### deployment.yaml
```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: home-services
spec:
  replicas: 3
  selector:
    matchLabels:
      app: home-services
  template:
    metadata:
      labels:
        app: home-services
    spec:
      containers:
      - name: app
        image: home-services:1.0.0
        ports:
        - containerPort: 8080
        env:
        - name: SPRING_DATASOURCE_URL
          valueFrom:
            secretKeyRef:
              name: db-secret
              key: url
        resources:
          requests:
            memory: "512Mi"
            cpu: "500m"
          limits:
            memory: "1Gi"
            cpu: "1000m"
        livenessProbe:
          httpGet:
            path: /actuator/health
            port: 8080
          initialDelaySeconds: 30
          periodSeconds: 10
        readinessProbe:
          httpGet:
            path: /actuator/health
            port: 8080
          initialDelaySeconds: 20
          periodSeconds: 5
---
apiVersion: v1
kind: Service
metadata:
  name: home-services
spec:
  selector:
    app: home-services
  ports:
  - port: 80
    targetPort: 8080
  type: LoadBalancer
```

**Deploy**:
```bash
kubectl apply -f deployment.yaml
```

---

## AWS Deployment

### Option 1: Elastic Beanstalk
```bash
# Install EB CLI
pip install awsebcli

# Initialize
eb init -p java-17 home-services

# Create environment
eb create production

# Deploy
eb deploy
```

### Option 2: ECS (Fargate)
1. Build Docker image
2. Push to ECR
3. Create ECS cluster
4. Define task definition
5. Create service with load balancer

### Option 3: EKS (Kubernetes)
1. Create EKS cluster
2. Configure kubectl
3. Apply Kubernetes manifests
4. Set up ingress controller

---

## Environment Variables

**Production configuration**:
```bash
# Database
DB_HOST=production-db.example.com
DB_PORT=5432
DB_NAME=marketplace
DB_USERNAME=marketplace_user
DB_PASSWORD=<secure-password>

# Redis
REDIS_HOST=production-redis.example.com
REDIS_PORT=6379

# Email
EMAIL_HOST=smtp.sendgrid.net
EMAIL_USERNAME=apikey
EMAIL_PASSWORD=<api-key>

# JWT
JWT_SECRET=<random-256-bit-secret>
JWT_EXPIRATION=86400000

# AWS (if using)
AWS_ACCESS_KEY_ID=<key>
AWS_SECRET_ACCESS_KEY=<secret>
AWS_REGION=us-east-1

# Monitoring
SENTRY_DSN=<sentry-dsn>
```

---

## Performance Optimization

### 1. Database Indexing
```sql
CREATE INDEX idx_booking_status ON booking(status);
CREATE INDEX idx_booking_provider ON booking(provider_id);
CREATE INDEX idx_booking_created ON booking(created_at DESC);
CREATE INDEX idx_event_booking_time ON booking_event(booking_id, timestamp DESC);
```

### 2. Connection Pooling
```properties
spring.datasource.hikari.maximum-pool-size=20
spring.datasource.hikari.minimum-idle=5
spring.datasource.hikari.connection-timeout=30000
```

### 3. JVM Tuning
```bash
java -Xms512m -Xmx2g -XX:+UseG1GC -jar app.jar
```

---

## Backup Strategy

### Database Backups
```bash
# Daily automated backup
0 2 * * * pg_dump marketplace > /backups/marketplace_$(date +\%Y\%m\%d).sql

# Retention: 30 days
find /backups -name "marketplace_*.sql" -mtime +30 -delete
```

### Application State
- Redis snapshots every 15 minutes
- S3 backup for uploaded files (if any)

---

## Disaster Recovery

### RTO (Recovery Time Objective): 1 hour
### RPO (Recovery Point Objective): 15 minutes

**Recovery Steps**:
1. Restore database from latest backup
2. Spin up new application instances
3. Restore Redis from snapshot
4. Update DNS to point to new instances
5. Verify all services operational

---

## Security Hardening

### 1. HTTPS Only
```properties
server.ssl.enabled=true
server.ssl.key-store=classpath:keystore.p12
server.ssl.key-store-password=${KEYSTORE_PASSWORD}
server.ssl.key-store-type=PKCS12
```

### 2. CORS Configuration
```java
@Configuration
public class CorsConfig {
    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/api/**")
                    .allowedOrigins("https://yourdomain.com")
                    .allowedMethods("GET", "POST", "PUT", "DELETE")
                    .allowCredentials(true);
            }
        };
    }
}
```

### 3. Input Validation
```java
@PostMapping("/bookings")
public Booking createBooking(@Valid @RequestBody BookingRequest request) {
    // validation happens automatically
}

public class BookingRequest {
    @NotBlank
    @Size(min = 2, max = 100)
    private String customerName;
    
    @NotBlank
    private String serviceType;
    
    @NotBlank
    @Size(max = 500)
    private String address;
}
```

---

## Cost Estimation (AWS)

**Small Scale** (100 bookings/day):
- EC2 t3.small (2 instances): $30/month
- RDS PostgreSQL db.t3.micro: $15/month
- ElastiCache Redis t3.micro: $12/month
- Load Balancer: $20/month
- **Total**: ~$77/month

**Medium Scale** (1000 bookings/day):
- EC2 t3.medium (3 instances): $125/month
- RDS PostgreSQL db.t3.small: $30/month
- ElastiCache Redis t3.small: $25/month
- Load Balancer: $20/month
- **Total**: ~$200/month

---

## Monitoring Dashboards

### Key Metrics to Track
1. **Business Metrics**:
   - Bookings created per hour
   - Average time to completion
   - Provider rejection rate
   - Customer cancellation rate

2. **Technical Metrics**:
   - API response time (p50, p95, p99)
   - Error rate
   - Database query time
   - Cache hit rate

3. **Infrastructure Metrics**:
   - CPU usage
   - Memory usage
   - Disk I/O
   - Network throughput

---

## Support & Maintenance

### On-Call Rotation
- 24/7 coverage for critical issues
- Escalation path defined
- Runbook for common issues

### Regular Maintenance
- Weekly: Review logs and metrics
- Monthly: Security patches
- Quarterly: Performance review
- Annually: Architecture review

---

## Conclusion

This guide provides a roadmap from development to production. Implement phases incrementally based on your scale and requirements.

**Priority Order**:
1. Database migration (Phase 1)
2. Security (Phase 2)
3. Monitoring (Phase 5)
4. Async processing (Phase 3)
5. Caching (Phase 6)
6. Real-time updates (Phase 8)
