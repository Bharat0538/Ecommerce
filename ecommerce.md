E-Commerce Microservices Platform - System Design
I'll help you design a scalable, generic e-commerce platform that can handle millions of requests daily. Let me break this down into a comprehensive system design.
High-Level Architecture
Core Microservices

User Service - Authentication, authorization, user profiles
Catalog Service - Product listings, search, categories
Cart Service - Shopping cart management
Checkout Service - Order placement, payment processing
Inventory Service - Stock management, availability
Order Service - Order management, tracking
Payment Service - Payment gateway integration
Notification Service - Email, SMS, push notifications
Search Service - Elasticsearch-based product search
Media Service - Image/video management

Technology Stack
Core Framework:

Spring Boot 3.4.x
Java 21 (Virtual Threads for better throughput)
Spring Cloud for microservices patterns

Data Storage Strategy:
Strong Consistency (PostgreSQL):

User Service - User data, credentials
Order Service - Order records, order history
Payment Service - Transaction records
Inventory Service - Stock levels (with row-level locking)

Eventual Consistency (MongoDB):

Catalog Service - Product data (read-heavy)
Media Service - Metadata

Caching Layer (Redis):

Cart Service - Session-based carts
Catalog Service - Hot products, category data
User Service - Session tokens, user profiles
Inventory Service - Stock availability cache

Message Queue:

Apache Kafka - Event streaming, async processing
RabbitMQ - Task queues for notifications

Search:

Elasticsearch - Full-text search, faceted search

Service Mesh & Infrastructure:

Kubernetes for orchestration
Istio or Linkerd for service mesh
API Gateway (Spring Cloud Gateway)

Key Design Patterns
1. Database Per Service Pattern
   Each microservice owns its database schema.
2. Event-Driven Architecture
   Services communicate via events for loose coupling:

Order placed → Inventory update → Payment processing → Notification

3. CQRS (Command Query Responsibility Segregation)
   Separate read and write models for high-traffic services like Catalog.
4. Saga Pattern
   For distributed transactions (checkout process):

Orchestration-based saga for checkout flow
Choreography-based for event propagation

5. Circuit Breaker Pattern
   Using Resilience4j for fault tolerance.
   Handling Scale - Millions of Requests/Day
   Catalog Service (Read-Heavy):
   API Gateway → Load Balancer → Catalog Service Instances (10+)
   ↓
   Redis Cache (90% hit rate)
   ↓
   MongoDB Replica Set (3+ nodes)
   ↓
   Elasticsearch (Search queries)
   Inventory Service (Strong Consistency):
   API Gateway → Inventory Service
   ↓
   Redis (Stock availability cache)
   ↓
   PostgreSQL (ACID transactions)
   - Row-level locking for updates
   - Read replicas for queries
   Cart Service (High Throughput):
   API Gateway → Cart Service
   ↓
   Redis Cluster (Primary storage)
   ↓
   Kafka (Cart events for analytics)
   Checkout Service (Critical Path):
   Checkout Request → Saga Orchestrator
   ↓
   ┌────────────────────┼────────────────────┐
   ↓                    ↓                    ↓
   Inventory Check    Payment Process    Order Creation
   (PostgreSQL)       (Payment Gateway)   (PostgreSQL)
   Data Consistency Strategies
   Strong Consistency (ACID):

Inventory updates - PostgreSQL with serializable isolation
Payment transactions - Two-phase commit or saga
Order creation - Transactional outbox pattern

Eventual Consistency:

Catalog updates - Event-driven sync to read replicas
Cart abandonment - Async processing
Analytics data - Batch processing

Hybrid Approach for Inventory:
java// Pessimistic locking for critical updates
@Transactional(isolation = Isolation.SERIALIZABLE)
public void reserveStock(String productId, int quantity) {
// Row-level lock
Product product = repository.findByIdForUpdate(productId);

    if (product.getStock() >= quantity) {
        product.setStock(product.getStock() - quantity);
        repository.save(product);
        
        // Update Redis cache
        redisTemplate.opsForValue().set(
            "stock:" + productId, 
            product.getStock()
        );
        
        // Publish event
        kafkaTemplate.send("inventory-updated", event);
    } else {
        throw new InsufficientStockException();
    }
}
API Gateway Configuration
Rate Limiting:

User-based: 1000 req/min
Anonymous: 100 req/min
Checkout: 50 req/min per user

Caching Strategy:

Catalog reads: 5-minute TTL
Product details: 10-minute TTL
User profile: 30-minute TTL

Monitoring & Observability

Distributed Tracing: OpenTelemetry + Jaeger
Metrics: Prometheus + Grafana
Logging: ELK Stack (Elasticsearch, Logstash, Kibana)
APM: Spring Boot Actuator + Micrometer

Security

Authentication: OAuth 2.0 + JWT
Authorization: Role-based access control (RBAC)
API Gateway: Rate limiting, DDoS protection
Data: Encryption at rest and in transit
Secrets: HashiCorp Vault or AWS Secrets Manager

Service Communication
Synchronous (REST/gRPC):

User authentication
Checkout validation
Payment processing

Asynchronous (Kafka Events):

Order placed
Inventory updated
Payment confirmed
Notification triggers

Would you like me to:

Create detailed Spring Boot project structures for each service?
Provide database schemas with migration scripts?
Show code examples for critical patterns (Saga, CQRS, Circuit Breaker)?
Design the Kubernetes deployment manifests?
Create API documentation and contracts?

Let me know which aspects you'd like to dive deeper into, and I'll provide the implementation details!Can you explain the flow of this project like request start to end when user visit the service via frontend3:59 PMComplete Request Flow - User Journey Through E-Commerce Platform
Let me walk you through different user scenarios from start to finish, showing how requests flow through the microservices architecture.
Scenario 1: User Browses Products (Anonymous User)
Flow Diagram:
Browser → CDN → Load Balancer → API Gateway → Catalog Service → Redis/MongoDB → Response
Detailed Flow:
Step 1: Initial Page Load
1. User opens www.ecommerce.com
   ↓
2. Browser requests static assets (HTML/CSS/JS)
   ↓
3. CDN (CloudFront/Cloudflare) serves cached assets
   ↓
4. React/Angular app loads in browser
   Step 2: Fetch Product Listings
   Frontend Request:
   GET /api/catalog/products?category=electronics&page=1&size=20

Flow:
Browser
↓
CDN/Load Balancer
↓
API Gateway (Spring Cloud Gateway)
├─ Rate Limiting Check (100 req/min for anonymous)
├─ Request Validation
├─ Add Correlation ID: X-Request-ID: uuid-1234
└─ Route to Catalog Service
↓
Catalog Service (Instance 1 of 10)
├─ @GetMapping("/products")
├─ Check Redis Cache: "catalog:electronics:page1"
│   └─ CACHE HIT (90% of requests)
│       └─ Return cached JSON
│
└─ CACHE MISS (10% of requests)
├─ Query MongoDB: db.products.find({category: "electronics"})
├─ Apply pagination, sorting
├─ Store in Redis (TTL: 5 minutes)
└─ Return response

Response:
{
"products": [...],
"totalPages": 50,
"currentPage": 1,
"cached": true
}
Step 3: View Product Details
Frontend Request:
GET /api/catalog/products/PROD-12345

Flow:
API Gateway
↓
Catalog Service
├─ Check Redis: "product:PROD-12345"
│   └─ CACHE HIT
│       └─ Return product details
│
└─ CACHE MISS
├─ Query MongoDB
├─ Query Media Service (async) for images
├─ Check Inventory Service for availability
│   ↓
│   Inventory Service
│   └─ Check Redis: "stock:PROD-12345"
│       └─ Return: { available: true, quantity: 150 }
│
└─ Aggregate response and cache

Parallel Requests (fan-out):
├─ Get product reviews from Review Service
├─ Get related products from Recommendation Service (ML-based)
└─ Get pricing from Pricing Service (dynamic pricing)

Response:
{
"id": "PROD-12345",
"name": "iPhone 15 Pro",
"price": 999.99,
"availability": "In Stock",
"images": [...],
"reviews": {...},
"relatedProducts": [...]
}

Scenario 2: User Registration & Login
Registration Flow:
Frontend Request:
POST /api/users/register
{
"email": "john@example.com",
"password": "securePass123",
"name": "John Doe"
}

Flow:
API Gateway
↓
User Service
├─ Validate input (email format, password strength)
├─ Check if email exists in PostgreSQL
├─ Hash password using BCrypt
├─ Save to PostgreSQL:
│   INSERT INTO users (email, password_hash, name, created_at)
│
├─ Publish Kafka Event:
│   Topic: "user-registered"
│   Event: {userId, email, timestamp}
│       ↓
│       Notification Service (Async)
│       └─ Send welcome email via email provider
│
└─ Return response

Response:
{
"userId": "USER-789",
"message": "Registration successful",
"nextStep": "verify-email"
}
Login Flow:
Frontend Request:
POST /api/auth/login
{
"email": "john@example.com",
"password": "securePass123"
}

Flow:
API Gateway
↓
User Service (Auth Controller)
├─ Query PostgreSQL: SELECT * FROM users WHERE email = ?
├─ Verify password with BCrypt
├─ Generate JWT Token:
│   {
│     "sub": "USER-789",
│     "email": "john@example.com",
│     "roles": ["CUSTOMER"],
│     "exp": 1735689600
│   }
│
├─ Generate Refresh Token
├─ Store session in Redis:
│   Key: "session:USER-789"
│   Value: {refreshToken, lastLogin, deviceInfo}
│   TTL: 7 days
│
└─ Return tokens

Response:
{
"accessToken": "eyJhbGc...",
"refreshToken": "refresh_abc123",
"expiresIn": 3600,
"user": {
"id": "USER-789",
"name": "John Doe",
"email": "john@example.com"
}
}

Frontend stores:
- accessToken in memory (React state)
- refreshToken in httpOnly cookie

Scenario 3: Authenticated User Adds Items to Cart
Frontend Request:
POST /api/cart/items
Headers: Authorization: Bearer eyJhbGc...
{
"productId": "PROD-12345",
"quantity": 2
}

Flow:
API Gateway
├─ Extract JWT from Authorization header
├─ Validate JWT signature
├─ Extract userId from token: "USER-789"
├─ Add userId to request header: X-User-ID: USER-789
└─ Route to Cart Service
↓
Cart Service
├─ Verify product availability (call Inventory Service)
│   ↓
│   Inventory Service (Sync Call via Feign Client)
│   ├─ Check Redis: "stock:PROD-12345"
│   └─ Return: { available: true, quantity: 150 }
│
├─ Check if cart exists in Redis
│   Key: "cart:USER-789"
│
├─ Update cart:
│   {
│     "userId": "USER-789",
│     "items": [
│       {
│         "productId": "PROD-12345",
│         "quantity": 2,
│         "price": 999.99,
│         "addedAt": "2025-02-14T10:30:00Z"
│       }
│     ],
│     "totalItems": 2,
│     "subtotal": 1999.98
│   }
│
├─ Store in Redis (TTL: 7 days)
├─ Publish Kafka Event:
│   Topic: "cart-updated"
│   Event: {userId, productId, action: "ADDED"}
│       ↓
│       Analytics Service (Async)
│       └─ Track user behavior for recommendations
│
└─ Return updated cart

Response:
{
"cartId": "CART-789",
"items": [...],
"totalItems": 2,
"subtotal": 1999.98
}

Scenario 4: Complete Checkout Process (Most Complex Flow)
Frontend Request:
POST /api/checkout/orders
Headers: Authorization: Bearer eyJhbGc...
{
"cartId": "CART-789",
"shippingAddress": {...},
"paymentMethod": "CREDIT_CARD",
"paymentDetails": {...}
}

Flow - SAGA ORCHESTRATION PATTERN:

API Gateway
↓
Checkout Service (Saga Orchestrator)
↓
┌─────────────────────────────────────────────────────────┐
│ SAGA: Order Placement (Distributed Transaction)         │
└─────────────────────────────────────────────────────────┘

Step 1: VALIDATE CART
Checkout Service → Cart Service
├─ Retrieve cart from Redis
├─ Validate items still exist
└─ Lock cart (set Redis key: "cart:USER-789:locked")

Step 2: RESERVE INVENTORY (Strong Consistency)
Checkout Service → Inventory Service
├─ For each item in cart:
│   @Transactional(isolation = SERIALIZABLE)
│   public void reserveStock(productId, quantity) {
│     
│     // Pessimistic lock in PostgreSQL
│     SELECT * FROM inventory
│     WHERE product_id = 'PROD-12345'
│     FOR UPDATE;
│     
│     // Check availability
│     if (current_stock >= quantity) {
│       // Create reservation
│       INSERT INTO stock_reservations
│       (reservation_id, product_id, quantity, user_id, expires_at)
│       VALUES (uuid, 'PROD-12345', 2, 'USER-789', now() + 10 min);
│       
│       // Update available stock
│       UPDATE inventory
│       SET available_stock = available_stock - 2
│       WHERE product_id = 'PROD-12345';
│       
│       // Invalidate Redis cache
│       redisTemplate.delete("stock:PROD-12345");
│       
│       COMMIT;
│       return SUCCESS;
│     } else {
│       ROLLBACK;
│       return INSUFFICIENT_STOCK;
│     }
│   }
│
└─ If any item fails → COMPENSATE (release all reservations)

Step 3: CREATE ORDER (Strong Consistency)
Checkout Service → Order Service
├─ Create order in PostgreSQL:
│   INSERT INTO orders (order_id, user_id, status, total_amount)
│   VALUES ('ORD-123', 'USER-789', 'PENDING', 1999.98);
│   
│   INSERT INTO order_items (order_id, product_id, quantity, price)
│   VALUES ('ORD-123', 'PROD-12345', 2, 999.99);
│
└─ Return order_id

Step 4: PROCESS PAYMENT
Checkout Service → Payment Service
├─ Call Payment Gateway (Stripe/PayPal)
│   POST https://api.stripe.com/v1/charges
│   {
│     "amount": 199998,  // cents
│     "currency": "usd",
│     "source": "tok_visa",
│     "description": "Order ORD-123"
│   }
│
├─ Save transaction in PostgreSQL:
│   INSERT INTO payment_transactions
│   (transaction_id, order_id, amount, status, gateway_response)
│   VALUES ('TXN-456', 'ORD-123', 1999.98, 'SUCCESS', {...});
│
└─ Payment Result:
├─ SUCCESS → Continue to Step 5
└─ FAILURE → COMPENSATE
├─ Release inventory reservations
├─ Update order status to 'FAILED'
└─ Return error to user

Step 5: CONFIRM ORDER
Checkout Service
├─ Update order status in PostgreSQL:
│   UPDATE orders
│   SET status = 'CONFIRMED', payment_id = 'TXN-456'
│   WHERE order_id = 'ORD-123';
│
├─ Convert reservations to final deductions:
│   Inventory Service
│   └─ DELETE FROM stock_reservations WHERE order_id = 'ORD-123';
│      UPDATE inventory SET sold_stock = sold_stock + 2;
│
└─ Clear cart from Redis:
DELETE "cart:USER-789"

Step 6: PUBLISH EVENTS (Async - Fire and Forget)
Kafka Events Published:

Topic: "order-confirmed"
Event: {orderId: "ORD-123", userId: "USER-789", total: 1999.98}
↓
Consumers:
├─ Notification Service
│   └─ Send order confirmation email
│   └─ Send SMS notification
│
├─ Shipping Service
│   └─ Create shipping label
│   └─ Notify warehouse
│
├─ Analytics Service
│   └─ Update sales metrics
│   └─ Track conversion funnel
│
└─ Recommendation Service
└─ Update user preferences

Final Response to Frontend:
{
"orderId": "ORD-123",
"status": "CONFIRMED",
"paymentStatus": "PAID",
"estimatedDelivery": "2025-02-20",
"trackingUrl": "/orders/ORD-123/track",
"total": 1999.98
}

Saga Duration: ~2-3 seconds
Compensation Flow (If Payment Fails):
Payment Failed at Step 4
↓
Checkout Service (Saga Orchestrator)
↓
COMPENSATION TRANSACTION:

1. Inventory Service
   ├─ Release reservations
   └─ UPDATE inventory SET available_stock = available_stock + 2

2. Order Service
   ├─ Update order status
   └─ UPDATE orders SET status = 'FAILED', failure_reason = 'PAYMENT_DECLINED'

3. Cart Service
   ├─ Unlock cart
   └─ DELETE "cart:USER-789:locked"

4. Return Error to User
   {
   "error": "PAYMENT_FAILED",
   "message": "Your payment was declined. Please try another payment method.",
   "orderId": "ORD-123",
   "status": "FAILED"
   }

Scenario 5: User Tracks Order
Frontend Request:
GET /api/orders/ORD-123/track
Headers: Authorization: Bearer eyJhbGc...

Flow:
API Gateway
↓
Order Service
├─ Verify user owns this order (userId from JWT)
├─ Check Redis cache: "order:ORD-123:status"
│   └─ CACHE HIT (refresh every 5 minutes)
│
└─ CACHE MISS
├─ Query PostgreSQL:
│   SELECT o.*, s.status, s.location, s.updated_at
│   FROM orders o
│   LEFT JOIN shipping s ON o.order_id = s.order_id
│   WHERE o.order_id = 'ORD-123'
│
├─ Query Shipping Service (async):
│   GET /api/shipping/track/{trackingNumber}
│   └─ Returns real-time location from carrier API
│
└─ Cache in Redis (TTL: 5 minutes)

Response:
{
"orderId": "ORD-123",
"status": "IN_TRANSIT",
"timeline": [
{"status": "CONFIRMED", "timestamp": "2025-02-14T10:45:00Z"},
{"status": "PACKED", "timestamp": "2025-02-14T14:30:00Z"},
{"status": "SHIPPED", "timestamp": "2025-02-15T09:00:00Z"},
{"status": "IN_TRANSIT", "timestamp": "2025-02-16T06:00:00Z", "location": "Chicago, IL"}
],
"estimatedDelivery": "2025-02-20",
"carrier": "FedEx",
"trackingNumber": "FDX-789456123"
}

Performance Optimizations
1. Caching Strategy by Service
   Catalog Service (Redis):
- Product listings: 5 min TTL
- Product details: 10 min TTL
- Categories: 1 hour TTL

Inventory Service (Redis):
- Stock availability: 1 min TTL
- Invalidate on every stock update

Cart Service (Redis):
- Primary data store
- 7 days TTL
- Refresh on every interaction

User Service (Redis):
- User profiles: 30 min TTL
- Sessions: 7 days TTL
2. Database Connection Pooling
   yamlspring:
   datasource:
   hikari:
   maximum-pool-size: 20
   minimum-idle: 10
   connection-timeout: 30000
   idle-timeout: 600000
   max-lifetime: 1800000
```

### 3. **Async Processing**
```
Synchronous (must wait):
- Payment processing
- Inventory reservation
- Order creation

Asynchronous (fire and forget):
- Email notifications
- SMS alerts
- Analytics tracking
- Recommendation updates
- Search index updates
```

---

## Monitoring & Observability in Real Request

Every request gets:
```
Headers added by API Gateway:
- X-Request-ID: uuid-1234-5678
- X-User-ID: USER-789 (if authenticated)
- X-Correlation-ID: correlation-uuid

Distributed Tracing (OpenTelemetry):
Span 1: API Gateway (5ms)
↓
Span 2: Catalog Service (20ms)
├─ Span 3: Redis Cache Check (2ms)
└─ Span 4: MongoDB Query (15ms)

Total Request Time: 42ms

Logged to ELK Stack:
{
"requestId": "uuid-1234-5678",
"userId": "USER-789",
"service": "catalog-service",
"endpoint": "/api/catalog/products/PROD-12345",
"duration": 42,
"cacheHit": true,
"timestamp": "2025-02-14T10:30:00Z"
}

4:28 PMComplete Database Schemas, Kafka Event Schemas, and OpenAPI Specs
I'll create comprehensive schemas and API contracts for all microservices.
1. DATABASE SCHEMAS
   User Service - PostgreSQL
   sql-- ============================================
   -- USER SERVICE DATABASE SCHEMA
   -- ============================================

-- Users table
CREATE TABLE users (
user_id VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid(),
email VARCHAR(255) UNIQUE NOT NULL,
password_hash VARCHAR(255) NOT NULL,
first_name VARCHAR(100) NOT NULL,
last_name VARCHAR(100) NOT NULL,
phone_number VARCHAR(20),
status VARCHAR(20) DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE', 'SUSPENDED', 'DELETED')),
email_verified BOOLEAN DEFAULT FALSE,
phone_verified BOOLEAN DEFAULT FALSE,
created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
last_login_at TIMESTAMP WITH TIME ZONE,
failed_login_attempts INT DEFAULT 0,
locked_until TIMESTAMP WITH TIME ZONE
);

-- User roles
CREATE TABLE roles (
role_id VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid(),
role_name VARCHAR(50) UNIQUE NOT NULL CHECK (role_name IN ('CUSTOMER', 'ADMIN', 'VENDOR', 'SUPPORT')),
description TEXT,
created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- User-Role mapping
CREATE TABLE user_roles (
user_id VARCHAR(36) REFERENCES users(user_id) ON DELETE CASCADE,
role_id VARCHAR(36) REFERENCES roles(role_id) ON DELETE CASCADE,
assigned_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
PRIMARY KEY (user_id, role_id)
);

-- User addresses
CREATE TABLE addresses (
address_id VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid(),
user_id VARCHAR(36) REFERENCES users(user_id) ON DELETE CASCADE,
address_type VARCHAR(20) CHECK (address_type IN ('SHIPPING', 'BILLING', 'BOTH')),
is_default BOOLEAN DEFAULT FALSE,
full_name VARCHAR(200) NOT NULL,
phone_number VARCHAR(20) NOT NULL,
address_line1 VARCHAR(255) NOT NULL,
address_line2 VARCHAR(255),
city VARCHAR(100) NOT NULL,
state VARCHAR(100) NOT NULL,
postal_code VARCHAR(20) NOT NULL,
country VARCHAR(100) NOT NULL,
landmark VARCHAR(255),
latitude DECIMAL(10, 8),
longitude DECIMAL(11, 8),
created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- User preferences
CREATE TABLE user_preferences (
user_id VARCHAR(36) PRIMARY KEY REFERENCES users(user_id) ON DELETE CASCADE,
language VARCHAR(10) DEFAULT 'en',
currency VARCHAR(3) DEFAULT 'USD',
notification_email BOOLEAN DEFAULT TRUE,
notification_sms BOOLEAN DEFAULT TRUE,
notification_push BOOLEAN DEFAULT TRUE,
marketing_emails BOOLEAN DEFAULT FALSE,
theme VARCHAR(20) DEFAULT 'LIGHT',
preferences_json JSONB,
updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Refresh tokens
CREATE TABLE refresh_tokens (
token_id VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid(),
user_id VARCHAR(36) REFERENCES users(user_id) ON DELETE CASCADE,
token_hash VARCHAR(255) NOT NULL,
device_info VARCHAR(500),
ip_address VARCHAR(45),
expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
revoked_at TIMESTAMP WITH TIME ZONE,
is_active BOOLEAN DEFAULT TRUE
);

-- Indexes
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_status ON users(status);
CREATE INDEX idx_addresses_user_id ON addresses(user_id);
CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens(user_id);
CREATE INDEX idx_refresh_tokens_expires ON refresh_tokens(expires_at);

-- Trigger for updated_at
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
NEW.updated_at = CURRENT_TIMESTAMP;
RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER update_users_updated_at BEFORE UPDATE ON users
FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_addresses_updated_at BEFORE UPDATE ON addresses
FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();
Catalog Service - MongoDB
javascript// ============================================
// CATALOG SERVICE - MONGODB SCHEMA
// ============================================

// Products Collection
db.createCollection("products", {
validator: {
$jsonSchema: {
bsonType: "object",
required: ["productId", "name", "sku", "category", "status", "pricing"],
properties: {
productId: {
bsonType: "string",
description: "Unique product identifier"
},
sku: {
bsonType: "string",
description: "Stock Keeping Unit - must be unique"
},
name: {
bsonType: "string",
description: "Product name"
},
description: {
bsonType: "string"
},
shortDescription: {
bsonType: "string"
},
category: {
bsonType: "object",
required: ["categoryId", "categoryName"],
properties: {
categoryId: { bsonType: "string" },
categoryName: { bsonType: "string" },
subcategory: { bsonType: "string" },
tags: { bsonType: "array", items: { bsonType: "string" } }
}
},
brand: {
bsonType: "object",
properties: {
brandId: { bsonType: "string" },
brandName: { bsonType: "string" }
}
},
pricing: {
bsonType: "object",
required: ["currency", "basePrice"],
properties: {
currency: { bsonType: "string" },
basePrice: { bsonType: "decimal" },
sellingPrice: { bsonType: "decimal" },
discount: {
bsonType: "object",
properties: {
type: { enum: ["PERCENTAGE", "FIXED"] },
value: { bsonType: "decimal" },
validFrom: { bsonType: "date" },
validTo: { bsonType: "date" }
}
},
taxRate: { bsonType: "decimal" }
}
},
images: {
bsonType: "array",
items: {
bsonType: "object",
properties: {
url: { bsonType: "string" },
altText: { bsonType: "string" },
isPrimary: { bsonType: "bool" },
order: { bsonType: "int" }
}
}
},
videos: {
bsonType: "array",
items: {
bsonType: "object",
properties: {
url: { bsonType: "string" },
thumbnailUrl: { bsonType: "string" },
duration: { bsonType: "int" }
}
}
},
specifications: {
bsonType: "object",
description: "Flexible specs - varies by category"
},
variants: {
bsonType: "array",
items: {
bsonType: "object",
properties: {
variantId: { bsonType: "string" },
sku: { bsonType: "string" },
attributes: { bsonType: "object" },
pricing: { bsonType: "object" },
images: { bsonType: "array" }
}
}
},
dimensions: {
bsonType: "object",
properties: {
weight: { bsonType: "decimal" },
weightUnit: { enum: ["kg", "lb", "g"] },
length: { bsonType: "decimal" },
width: { bsonType: "decimal" },
height: { bsonType: "decimal" },
dimensionUnit: { enum: ["cm", "inch", "m"] }
}
},
status: {
enum: ["ACTIVE", "INACTIVE", "DISCONTINUED", "OUT_OF_STOCK"]
},
seo: {
bsonType: "object",
properties: {
metaTitle: { bsonType: "string" },
metaDescription: { bsonType: "string" },
keywords: { bsonType: "array", items: { bsonType: "string" } },
slug: { bsonType: "string" }
}
},
rating: {
bsonType: "object",
properties: {
average: { bsonType: "decimal" },
count: { bsonType: "int" },
distribution: {
bsonType: "object",
properties: {
oneStar: { bsonType: "int" },
twoStar: { bsonType: "int" },
threeStar: { bsonType: "int" },
fourStar: { bsonType: "int" },
fiveStar: { bsonType: "int" }
}
}
}
},
vendorId: {
bsonType: "string"
},
createdAt: {
bsonType: "date"
},
updatedAt: {
bsonType: "date"
},
createdBy: {
bsonType: "string"
},
updatedBy: {
bsonType: "string"
}
}
}
}
});

// Indexes for Products
db.products.createIndex({ productId: 1 }, { unique: true });
db.products.createIndex({ sku: 1 }, { unique: true });
db.products.createIndex({ "category.categoryId": 1 });
db.products.createIndex({ "category.categoryName": 1 });
db.products.createIndex({ name: "text", description: "text", "category.tags": "text" });
db.products.createIndex({ status: 1 });
db.products.createIndex({ "pricing.sellingPrice": 1 });
db.products.createIndex({ "rating.average": -1 });
db.products.createIndex({ createdAt: -1 });

// Categories Collection
db.createCollection("categories", {
validator: {
$jsonSchema: {
bsonType: "object",
required: ["categoryId", "name", "level"],
properties: {
categoryId: { bsonType: "string" },
name: { bsonType: "string" },
slug: { bsonType: "string" },
description: { bsonType: "string" },
parentCategoryId: { bsonType: ["string", "null"] },
level: { bsonType: "int" },
icon: { bsonType: "string" },
imageUrl: { bsonType: "string" },
order: { bsonType: "int" },
isActive: { bsonType: "bool" },
metadata: { bsonType: "object" },
createdAt: { bsonType: "date" },
updatedAt: { bsonType: "date" }
}
}
}
});

db.categories.createIndex({ categoryId: 1 }, { unique: true });
db.categories.createIndex({ slug: 1 }, { unique: true });
db.categories.createIndex({ parentCategoryId: 1 });
db.categories.createIndex({ level: 1 });
Inventory Service - PostgreSQL
sql-- ============================================
-- INVENTORY SERVICE DATABASE SCHEMA
-- ============================================

-- Main inventory table
CREATE TABLE inventory (
inventory_id VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid(),
product_id VARCHAR(36) NOT NULL UNIQUE,
sku VARCHAR(100) NOT NULL UNIQUE,
warehouse_id VARCHAR(36) NOT NULL,
total_stock INT NOT NULL DEFAULT 0 CHECK (total_stock >= 0),
available_stock INT NOT NULL DEFAULT 0 CHECK (available_stock >= 0),
reserved_stock INT NOT NULL DEFAULT 0 CHECK (reserved_stock >= 0),
sold_stock INT NOT NULL DEFAULT 0 CHECK (sold_stock >= 0),
damaged_stock INT NOT NULL DEFAULT 0 CHECK (damaged_stock >= 0),
minimum_stock_level INT DEFAULT 10,
maximum_stock_level INT DEFAULT 1000,
reorder_point INT DEFAULT 20,
reorder_quantity INT DEFAULT 100,
location_code VARCHAR(50),
bin_number VARCHAR(50),
last_restocked_at TIMESTAMP WITH TIME ZONE,
created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
CONSTRAINT stock_balance CHECK (total_stock = available_stock + reserved_stock + sold_stock + damaged_stock)
);

-- Stock reservations (temporary holds during checkout)
CREATE TABLE stock_reservations (
reservation_id VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid(),
product_id VARCHAR(36) NOT NULL,
order_id VARCHAR(36),
user_id VARCHAR(36) NOT NULL,
quantity INT NOT NULL CHECK (quantity > 0),
status VARCHAR(20) DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'CONFIRMED', 'RELEASED', 'EXPIRED')),
expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
FOREIGN KEY (product_id) REFERENCES inventory(product_id)
);

-- Stock movements (audit trail)
CREATE TABLE stock_movements (
movement_id VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid(),
product_id VARCHAR(36) NOT NULL,
movement_type VARCHAR(30) NOT NULL CHECK (movement_type IN (
'PURCHASE', 'SALE', 'RETURN', 'ADJUSTMENT',
'DAMAGE', 'TRANSFER', 'RESERVATION', 'RELEASE'
)),
quantity INT NOT NULL,
from_warehouse_id VARCHAR(36),
to_warehouse_id VARCHAR(36),
reference_id VARCHAR(36),
reference_type VARCHAR(50),
notes TEXT,
performed_by VARCHAR(36) NOT NULL,
created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
FOREIGN KEY (product_id) REFERENCES inventory(product_id)
);

-- Warehouses
CREATE TABLE warehouses (
warehouse_id VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid(),
warehouse_code VARCHAR(20) UNIQUE NOT NULL,
name VARCHAR(200) NOT NULL,
address_line1 VARCHAR(255) NOT NULL,
address_line2 VARCHAR(255),
city VARCHAR(100) NOT NULL,
state VARCHAR(100) NOT NULL,
postal_code VARCHAR(20) NOT NULL,
country VARCHAR(100) NOT NULL,
latitude DECIMAL(10, 8),
longitude DECIMAL(11, 8),
contact_person VARCHAR(200),
contact_phone VARCHAR(20),
contact_email VARCHAR(255),
capacity INT,
is_active BOOLEAN DEFAULT TRUE,
created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Stock alerts
CREATE TABLE stock_alerts (
alert_id VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid(),
product_id VARCHAR(36) NOT NULL,
alert_type VARCHAR(30) CHECK (alert_type IN ('LOW_STOCK', 'OUT_OF_STOCK', 'OVERSTOCK', 'EXPIRING_RESERVATION')),
current_stock INT,
threshold_value INT,
message TEXT,
is_resolved BOOLEAN DEFAULT FALSE,
resolved_at TIMESTAMP WITH TIME ZONE,
created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
FOREIGN KEY (product_id) REFERENCES inventory(product_id)
);

-- Indexes
CREATE INDEX idx_inventory_product_id ON inventory(product_id);
CREATE INDEX idx_inventory_warehouse_id ON inventory(warehouse_id);
CREATE INDEX idx_inventory_available_stock ON inventory(available_stock);
CREATE INDEX idx_reservations_product_id ON stock_reservations(product_id);
CREATE INDEX idx_reservations_user_id ON stock_reservations(user_id);
CREATE INDEX idx_reservations_order_id ON stock_reservations(order_id);
CREATE INDEX idx_reservations_expires_at ON stock_reservations(expires_at);
CREATE INDEX idx_reservations_status ON stock_reservations(status);
CREATE INDEX idx_movements_product_id ON stock_movements(product_id);
CREATE INDEX idx_movements_created_at ON stock_movements(created_at DESC);
CREATE INDEX idx_alerts_product_id ON stock_alerts(product_id);
CREATE INDEX idx_alerts_is_resolved ON stock_alerts(is_resolved);

-- Trigger for updated_at
CREATE TRIGGER update_inventory_updated_at BEFORE UPDATE ON inventory
FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_warehouses_updated_at BEFORE UPDATE ON warehouses
FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();
Order Service - PostgreSQL
sql-- ============================================
-- ORDER SERVICE DATABASE SCHEMA
-- ============================================

-- Orders table
CREATE TABLE orders (
order_id VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid(),
order_number VARCHAR(50) UNIQUE NOT NULL,
user_id VARCHAR(36) NOT NULL,
status VARCHAR(30) NOT NULL DEFAULT 'PENDING' CHECK (status IN (
'PENDING', 'CONFIRMED', 'PROCESSING', 'SHIPPED',
'DELIVERED', 'CANCELLED', 'FAILED', 'REFUNDED', 'RETURNED'
)),
payment_status VARCHAR(30) DEFAULT 'PENDING' CHECK (payment_status IN (
'PENDING', 'PAID', 'FAILED', 'REFUNDED', 'PARTIALLY_REFUNDED'
)),
fulfillment_status VARCHAR(30) DEFAULT 'UNFULFILLED' CHECK (fulfillment_status IN (
'UNFULFILLED', 'PARTIALLY_FULFILLED', 'FULFILLED', 'RETURNED'
)),

    -- Pricing
    subtotal DECIMAL(12, 2) NOT NULL CHECK (subtotal >= 0),
    tax_amount DECIMAL(12, 2) DEFAULT 0 CHECK (tax_amount >= 0),
    shipping_cost DECIMAL(12, 2) DEFAULT 0 CHECK (shipping_cost >= 0),
    discount_amount DECIMAL(12, 2) DEFAULT 0 CHECK (discount_amount >= 0),
    total_amount DECIMAL(12, 2) NOT NULL CHECK (total_amount >= 0),
    currency VARCHAR(3) DEFAULT 'USD',
    
    -- Customer info
    customer_email VARCHAR(255) NOT NULL,
    customer_phone VARCHAR(20),
    
    -- Shipping address
    shipping_address_id VARCHAR(36),
    shipping_full_name VARCHAR(200),
    shipping_phone VARCHAR(20),
    shipping_address_line1 VARCHAR(255),
    shipping_address_line2 VARCHAR(255),
    shipping_city VARCHAR(100),
    shipping_state VARCHAR(100),
    shipping_postal_code VARCHAR(20),
    shipping_country VARCHAR(100),
    
    -- Billing address
    billing_address_id VARCHAR(36),
    billing_full_name VARCHAR(200),
    billing_address_line1 VARCHAR(255),
    billing_address_line2 VARCHAR(255),
    billing_city VARCHAR(100),
    billing_state VARCHAR(100),
    billing_postal_code VARCHAR(20),
    billing_country VARCHAR(100),
    
    -- Additional info
    notes TEXT,
    special_instructions TEXT,
    source VARCHAR(50) DEFAULT 'WEB',
    ip_address VARCHAR(45),
    user_agent TEXT,
    
    -- Timestamps
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    confirmed_at TIMESTAMP WITH TIME ZONE,
    shipped_at TIMESTAMP WITH TIME ZONE,
    delivered_at TIMESTAMP WITH TIME ZONE,
    cancelled_at TIMESTAMP WITH TIME ZONE,
    cancellation_reason TEXT
);

-- Order items
CREATE TABLE order_items (
order_item_id VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid(),
order_id VARCHAR(36) NOT NULL,
product_id VARCHAR(36) NOT NULL,
variant_id VARCHAR(36),
sku VARCHAR(100) NOT NULL,
product_name VARCHAR(500) NOT NULL,
quantity INT NOT NULL CHECK (quantity > 0),
unit_price DECIMAL(12, 2) NOT NULL CHECK (unit_price >= 0),
total_price DECIMAL(12, 2) NOT NULL CHECK (total_price >= 0),
tax_amount DECIMAL(12, 2) DEFAULT 0,
discount_amount DECIMAL(12, 2) DEFAULT 0,
product_snapshot JSONB,
created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
FOREIGN KEY (order_id) REFERENCES orders(order_id) ON DELETE CASCADE
);

-- Order status history
CREATE TABLE order_status_history (
history_id VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid(),
order_id VARCHAR(36) NOT NULL,
from_status VARCHAR(30),
to_status VARCHAR(30) NOT NULL,
changed_by VARCHAR(36),
notes TEXT,
created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
FOREIGN KEY (order_id) REFERENCES orders(order_id) ON DELETE CASCADE
);

-- Payment transactions
CREATE TABLE payment_transactions (
transaction_id VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid(),
order_id VARCHAR(36) NOT NULL,
payment_method VARCHAR(50) NOT NULL CHECK (payment_method IN (
'CREDIT_CARD', 'DEBIT_CARD', 'UPI', 'NET_BANKING',
'WALLET', 'COD', 'PAYPAL', 'STRIPE'
)),
amount DECIMAL(12, 2) NOT NULL,
currency VARCHAR(3) DEFAULT 'USD',
status VARCHAR(30) NOT NULL CHECK (status IN (
'PENDING', 'PROCESSING', 'SUCCESS', 'FAILED', 'REFUNDED', 'CANCELLED'
)),
gateway_name VARCHAR(50),
gateway_transaction_id VARCHAR(255),
gateway_response JSONB,
failure_reason TEXT,
created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
processed_at TIMESTAMP WITH TIME ZONE,
FOREIGN KEY (order_id) REFERENCES orders(order_id)
);

-- Refunds
CREATE TABLE refunds (
refund_id VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid(),
order_id VARCHAR(36) NOT NULL,
transaction_id VARCHAR(36),
refund_amount DECIMAL(12, 2) NOT NULL CHECK (refund_amount > 0),
refund_reason VARCHAR(50) CHECK (refund_reason IN (
'CUSTOMER_REQUEST', 'DEFECTIVE_PRODUCT', 'WRONG_ITEM',
'DAMAGED_SHIPPING', 'ORDER_CANCELLED', 'OTHER'
)),
refund_method VARCHAR(50),
status VARCHAR(30) DEFAULT 'PENDING' CHECK (status IN (
'PENDING', 'APPROVED', 'PROCESSING', 'COMPLETED', 'FAILED', 'REJECTED'
)),
notes TEXT,
processed_by VARCHAR(36),
created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
processed_at TIMESTAMP WITH TIME ZONE,
FOREIGN KEY (order_id) REFERENCES orders(order_id),
FOREIGN KEY (transaction_id) REFERENCES payment_transactions(transaction_id)
);

-- Shipping details
CREATE TABLE shipments (
shipment_id VARCHAR(36) PRIMARY KEY DEFAULT gen_random_uuid(),
order_id VARCHAR(36) NOT NULL,
tracking_number VARCHAR(100) UNIQUE,
carrier VARCHAR(100),
service_type VARCHAR(50),
status VARCHAR(30) DEFAULT 'PENDING' CHECK (status IN (
'PENDING', 'LABEL_CREATED', 'PICKED_UP', 'IN_TRANSIT',
'OUT_FOR_DELIVERY', 'DELIVERED', 'FAILED', 'RETURNED'
)),
shipped_at TIMESTAMP WITH TIME ZONE,
estimated_delivery_at TIMESTAMP WITH TIME ZONE,
delivered_at TIMESTAMP WITH TIME ZONE,
weight DECIMAL(10, 2),
weight_unit VARCHAR(10),
shipping_label_url TEXT,
tracking_url TEXT,
created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
FOREIGN KEY (order_id) REFERENCES orders(order_id)
);

-- Indexes
CREATE INDEX idx_orders_user_id ON orders(user_id);
CREATE INDEX idx_orders_status ON orders(status);
CREATE INDEX idx_orders_created_at ON orders(created_at DESC);
CREATE INDEX idx_orders_order_number ON orders(order_number);
CREATE INDEX idx_order_items_order_id ON order_items(order_id);
CREATE INDEX idx_order_items_product_id ON order_items(product_id);
CREATE INDEX idx_status_history_order_id ON order_status_history(order_id);
CREATE INDEX idx_payments_order_id ON payment_transactions(order_id);
CREATE INDEX idx_payments_status ON payment_transactions(status);
CREATE INDEX idx_refunds_order_id ON refunds(order_id);
CREATE INDEX idx_shipments_order_id ON shipments(order_id);
CREATE INDEX idx_shipments_tracking ON shipments(tracking_number);

-- Triggers
CREATE TRIGGER update_orders_updated_at BEFORE UPDATE ON orders
FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_shipments_updated_at BEFORE UPDATE ON shipments
FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

2. KAFKA EVENT SCHEMAS
   json// ============================================
   // KAFKA EVENT SCHEMAS (Avro Format)
   // ============================================

// ============================================
// USER EVENTS
// ============================================

// Topic: user-registered
{
"namespace": "com.ecommerce.events.user",
"type": "record",
"name": "UserRegisteredEvent",
"fields": [
{"name": "eventId", "type": "string"},
{"name": "eventType", "type": "string", "default": "USER_REGISTERED"},
{"name": "timestamp", "type": "long"},
{"name": "version", "type": "string", "default": "1.0"},
{
"name": "payload",
"type": {
"type": "record",
"name": "UserRegisteredPayload",
"fields": [
{"name": "userId", "type": "string"},
{"name": "email", "type": "string"},
{"name": "firstName", "type": "string"},
{"name": "lastName", "type": "string"},
{"name": "phone", "type": ["null", "string"], "default": null},
{"name": "registrationSource", "type": "string", "default": "WEB"},
{"name": "ipAddress", "type": ["null", "string"], "default": null}
]
}
},
{
"name": "metadata",
"type": {
"type": "record",
"name": "EventMetadata",
"fields": [
{"name": "correlationId", "type": "string"},
{"name": "causationId", "type": ["null", "string"], "default": null},
{"name": "source", "type": "string", "default": "user-service"}
]
}
}
]
}

// Topic: user-updated
{
"namespace": "com.ecommerce.events.user",
"type": "record",
"name": "UserUpdatedEvent",
"fields": [
{"name": "eventId", "type": "string"},
{"name": "eventType", "type": "string", "default": "USER_UPDATED"},
{"name": "timestamp", "type": "long"},
{"name": "version", "type": "string", "default": "1.0"},
{
"name": "payload",
"type": {
"type": "record",
"name": "UserUpdatedPayload",
"fields": [
{"name": "userId", "type": "string"},
{"name": "updatedFields", "type": {"type": "map", "values": "string"}},
{"name": "updatedBy", "type": "string"}
]
}
},
{"name": "metadata", "type": "EventMetadata"}
]
}

// ============================================
// CATALOG EVENTS
// ============================================

// Topic: product-created
{
"namespace": "com.ecommerce.events.catalog",
"type": "record",
"name": "ProductCreatedEvent",
"fields": [
{"name": "eventId", "type": "string"},
{"name": "eventType", "type": "string", "default": "PRODUCT_CREATED"},
{"name": "timestamp", "type": "long"},
{"name": "version", "type": "string", "default": "1.0"},
{
"name": "payload",
"type": {
"type": "record",
"name": "ProductCreatedPayload",
"fields": [
{"name": "productId", "type": "string"},
{"name": "sku", "type": "string"},
{"name": "name", "type": "string"},
{"name": "categoryId", "type": "string"},
{"name": "categoryName", "type": "string"},
{"name": "brandId", "type": ["null", "string"], "default": null},
{"name": "basePrice", "type": "double"},
{"name": "sellingPrice", "type": "double"},
{"name": "currency", "type": "string", "default": "USD"},
{"name": "status", "type": "string", "default": "ACTIVE"},
{"name": "vendorId", "type": ["null", "string"], "default": null},
{"name": "createdBy", "type": "string"}
]
}
},
{"name": "metadata", "type": "EventMetadata"}
]
}

// Topic: product-updated
{
"namespace": "com.ecommerce.events.catalog",
"type": "record",
"name": "ProductUpdatedEvent",
"fields": [
{"name": "eventId", "type": "string"},
{"name": "eventType", "type": "string", "default": "PRODUCT_UPDATED"},
{"name": "timestamp", "type": "long"},
{"name": "version", "type": "string", "default": "1.0"},
{
"name": "payload",
"type": {
"type": "record",
"name": "ProductUpdatedPayload",
"fields": [
{"name": "productId", "type": "string"},
{"name": "sku", "type": "string"},
{
"name": "changes",
"type": {
"type": "array",
"items": {
"type": "record",
"name": "FieldChange",
"fields": [
{"name": "fieldName", "type": "string"},
{"name": "oldValue", "type": ["null", "string"], "default": null},
{"name": "newValue", "type": "string"}
]
}
}
},
{"name": "updatedBy", "type": "string"}
]
}
},
{"name": "metadata", "type": "EventMetadata"}
]
}

// Topic: product-price-changed
{
"namespace": "com.ecommerce.events.catalog",
"type": "record",
"name": "ProductPriceChangedEvent",
"fields": [
{"name": "eventId", "type": "string"},
{"name": "eventType", "type": "string", "default": "PRODUCT_PRICE_CHANGED"},
{"name": "timestamp", "type": "long"},
{
"name": "payload",
"type": {
"type": "record",
"name": "ProductPriceChangedPayload",
"fields": [
{"name": "productId", "type": "string"},
{"name": "sku", "type": "string"},
{"name": "oldPrice", "type": "double"},
{"name": "newPrice", "type": "double"},
{"name": "currency", "type": "string"},
{"name": "effectiveFrom", "type": "long"},
{"name": "reason", "type": ["null", "string"], "default": null}
]
}
},
{"name": "metadata", "type": "EventMetadata"}
]
}

// ============================================
// INVENTORY EVENTS
// ============================================

// Topic: inventory-updated
{
"namespace": "com.ecommerce.events.inventory",
"type": "record",
"name": "InventoryUpdatedEvent",
"fields": [
{"name": "eventId", "type": "string"},
{"name": "eventType", "type": "string", "default": "INVENTORY_UPDATED"},
{"name": "timestamp", "type": "long"},
{
"name": "payload",
"type": {
"type": "record",
"name": "InventoryUpdatedPayload",
"fields": [
{"name": "productId", "type": "string"},
{"name": "sku", "type": "string"},
{"name": "warehouseId", "type": "string"},
{"name": "previousAvailableStock", "type": "int"},
{"name": "currentAvailableStock", "type": "int"},
{"name": "previousReservedStock", "type": "int"},
{"name": "currentReservedStock", "type": "int"},
{"name": "movementType", "type": "string"},
{"name": "quantity", "type": "int"},
{"name": "referenceId", "type": ["null", "string"], "default": null},
{"name": "referenceType", "type": ["null", "string"], "default": null}
]
}
},
{"name": "metadata", "type": "EventMetadata"}
]
}

// Topic: stock-reserved
{
"namespace": "com.ecommerce.events.inventory",
"type": "record",
"name": "StockReservedEvent",
"fields": [
{"name": "eventId", "type": "string"},
{"name": "eventType", "type": "string", "default": "STOCK_RESERVED"},
{"name": "timestamp", "type": "long"},
{
"name": "payload",
"type": {
"type": "record",
"name": "StockReservedPayload",
"fields": [
{"name": "reservationId", "type": "string"},
{"name": "productId", "type": "string"},
{"name": "sku", "type": "string"},
{"name": "orderId", "type": ["null", "string"], "default": null},
{"name": "userId", "type": "string"},
{"name": "quantity", "type": "int"},
{"name": "expiresAt", "type": "long"},
{"name": "warehouseId", "type": "string"}
]
}
},
{"name": "metadata", "type": "EventMetadata"}
]
}

// Topic: stock-released
{
"namespace": "com.ecommerce.events.inventory",
"type": "record",
"name": "StockReleasedEvent",
"fields": [
{"name": "eventId", "type": "string"},
{"name": "eventType", "type": "string", "default": "STOCK_RELEASED"},
{"name": "timestamp", "type": "long"},
{
"name": "payload",
"type": {
"type": "record",
"name": "StockReleasedPayload",
"fields": [
{"name": "reservationId", "type": "string"},
{"name": "productId", "type": "string"},
{"name": "quantity", "type": "int"},
{"name": "reason", "type": "string"},
{"name": "orderId", "type": ["null", "string"], "default": null}
]
}
},
{"name": "metadata", "type": "EventMetadata"}
]
}

// Topic: low-stock-alert
{
"namespace": "com.ecommerce.events.inventory",
"type": "record",
"name": "LowStockAlertEvent",
"fields": [
{"name": "eventId", "type": "string"},
{"name": "eventType", "type": "string", "default": "LOW_STOCK_ALERT"},
{"name": "timestamp", "type": "long"},
{
"name": "payload",
"type": {
"type": "record",
"name": "LowStockAlertPayload",
"fields": [
{"name": "productId", "type": "string"},
{"name": "sku", "type": "string"},
{"name": "productName", "type": "string"},
{"name": "currentStock", "type": "int"},
{"name": "minimumStockLevel", "type": "int"},
{"name": "reorderPoint", "type": "int"},
{"name": "warehouseId", "type": "string"},
{"name": "severity", "type": "string", "default": "MEDIUM"}
]
}
},
{"name": "metadata", "type": "EventMetadata"}
]
}

// ============================================
// CART EVENTS
// ============================================

// Topic: cart-updated
{
"namespace": "com.ecommerce.events.cart",
"type": "record",
"name": "CartUpdatedEvent",
"fields": [
{"name": "eventId", "type": "string"},
{"name": "eventType", "type": "string", "default": "CART_UPDATED"},
{"name": "timestamp", "type": "long"},
{
"name": "payload",
"type": {
"type": "record",
"name": "CartUpdatedPayload",
"fields": [
{"name": "cartId", "type": "string"},
{"name": "userId", "type": "string"},
{"name": "action", "type": "string"},
{"name": "productId", "type": "string"},
{"name": "sku", "type": "string"},
{"name": "quantity", "type": "int"},
{"name": "totalItems", "type": "int"},
{"name": "subtotal", "type": "double"},
{"name": "currency", "type": "string"}
]
}
},
{"name": "metadata", "type": "EventMetadata"}
]
}

// Topic: cart-abandoned
{
"namespace": "com.ecommerce.events.cart",
"type": "record",
"name": "CartAbandonedEvent",
"fields": [
{"name": "eventId", "type": "string"},
{"name": "eventType", "type": "string", "default": "CART_ABANDONED"},
{"name": "timestamp", "type": "long"},
{
"name": "payload",
"type": {
"type": "record",
"name": "CartAbandonedPayload",
"fields": [
{"name": "cartId", "type": "string"},
{"name": "userId", "type": "string"},
{"name": "email", "type": "string"},
{
"name": "items",
"type": {
"type": "array",
"items": {
"type": "record",
"name": "CartItem",
"fields": [
{"name": "productId", "type": "string"},
{"name": "productName", "type": "string"},
{"name": "quantity", "type": "int"},
{"name": "price", "type": "double"}
]
}
}
},
{"name": "subtotal", "type": "double"},
{"name": "abandonedAt", "type": "long"},
{"name": "lastUpdatedAt", "type": "long"}
]
}
},
{"name": "metadata", "type": "EventMetadata"}
]
}

// ============================================
// ORDER EVENTS
// ============================================

// Topic: order-created
{
"namespace": "com.ecommerce.events.order",
"type": "record",
"name": "OrderCreatedEvent",
"fields": [
{"name": "eventId", "type": "string"},
{"name": "eventType", "type": "string", "default": "ORDER_CREATED"},
{"name": "timestamp", "type": "long"},
{
"name": "payload",
"type": {
"type": "record",
"name": "OrderCreatedPayload",
"fields": [
{"name": "orderId", "type": "string"},
{"name": "orderNumber", "type": "string"},
{"name": "userId", "type": "string"},
{"name": "customerEmail", "type": "string"},
{"name": "totalAmount", "type": "double"},
{"name": "currency", "type": "string"},
{
"name": "items",
"type": {
"type": "array",
"items": {
"type": "record",
"name": "OrderItem",
"fields": [
{"name": "productId", "type": "string"},
{"name": "sku", "type": "string"},
{"name": "productName", "type": "string"},
{"name": "quantity", "type": "int"},
{"name": "unitPrice", "type": "double"},
{"name": "totalPrice", "type": "double"}
]
}
}
},
{
"name": "shippingAddress",
"type": {
"type": "record",
"name": "Address",
"fields": [
{"name": "fullName", "type": "string"},
{"name": "phone", "type": "string"},
{"name": "addressLine1", "type": "string"},
{"name": "addressLine2", "type": ["null", "string"], "default": null},
{"name": "city", "type": "string"},
{"name": "state", "type": "string"},
{"name": "postalCode", "type": "string"},
{"name": "country", "type": "string"}
]
}
},
{"name": "paymentMethod", "type": "string"},
{"name": "source", "type": "string"}
]
}
},
{"name": "metadata", "type": "EventMetadata"}
]
}

// Topic: order-confirmed
{
"namespace": "com.ecommerce.events.order",
"type": "record",
"name": "OrderConfirmedEvent",
"fields": [
{"name": "eventId", "type": "string"},
{"name": "eventType", "type": "string", "default": "ORDER_CONFIRMED"},
{"name": "timestamp", "type": "long"},
{
"name": "payload",
"type": {
"type": "record",
"name": "OrderConfirmedPayload",
"fields": [
{"name": "orderId", "type": "string"},
{"name": "orderNumber", "type": "string"},
{"name": "userId", "type": "string"},
{"name": "customerEmail", "type": "string"},
{"name": "totalAmount", "type": "double"},
{"name": "paymentId", "type": "string"},
{"name": "confirmedAt", "type": "long"},
{
"name": "items",
"type": {
"type": "array",
"items": "OrderItem"
}
}
]
}
},
{"name": "metadata", "type": "EventMetadata"}
]
}

// Topic: order-shipped
{
"namespace": "com.ecommerce.events.order",
"type": "record",
"name": "OrderShippedEvent",
"fields": [
{"name": "eventId", "type": "string"},
{"name": "eventType", "type": "string", "default": "ORDER_SHIPPED"},
{"name": "timestamp", "type": "long"},
{
"name": "payload",
"type": {
"type": "record",
"name": "OrderShippedPayload",
"fields": [
{"name": "orderId", "type": "string"},
{"name": "orderNumber", "type": "string"},
{"name": "shipmentId", "type": "string"},
{"name": "trackingNumber", "type": "string"},
{"name": "carrier", "type": "string"},
{"name": "trackingUrl", "type": ["null", "string"], "default": null},
{"name": "estimatedDeliveryAt", "type": ["null", "long"], "default": null},
{"name": "shippedAt", "type": "long"}
]
}
},
{"name": "metadata", "type": "EventMetadata"}
]
}

// Topic: order-delivered
{
"namespace": "com.ecommerce.events.order",
"type": "record",
"name": "OrderDeliveredEvent",
"fields": [
{"name": "eventId", "type": "string"},
{"name": "eventType", "type": "string", "default": "ORDER_DELIVERED"},
{"name": "timestamp", "type": "long"},
{
"name": "payload",
"type": {
"type": "record",
"name": "OrderDeliveredPayload",
"fields": [
{"name": "orderId", "type": "string"},
{"name": "orderNumber", "type": "string"},
{"name": "shipmentId", "type": "string"},
{"name": "deliveredAt", "type": "long"},
{"name": "deliveredTo", "type": ["null", "string"], "default": null},
{"name": "signature", "type": ["null", "string"], "default": null}
]
}
},
{"name": "metadata", "type": "EventMetadata"}
]
}

// Topic: order-cancelled
{
"namespace": "com.ecommerce.events.order",
"type": "record",
"name": "OrderCancelledEvent",
"fields": [
{"name": "eventId", "type": "string"},
{"name": "eventType", "type": "string", "default": "ORDER_CANCELLED"},
{"name": "timestamp", "type": "long"},
{
"name": "payload",
"type": {
"type": "record",
"name": "OrderCancelledPayload",
"fields": [
{"name": "orderId", "type": "string"},
{"name": "orderNumber", "type": "string"},
{"name": "userId", "type": "string"},
{"name": "reason", "type": "string"},
{"name": "cancelledBy", "type": "string"},
{"name": "refundAmount", "type": ["null", "double"], "default": null},
{"name": "cancelledAt", "type": "long"}
]
}
},
{"name": "metadata", "type": "EventMetadata"}
]
}

// ============================================
// PAYMENT EVENTS
// ============================================

// Topic: payment-initiated
{
"namespace": "com.ecommerce.events.payment",
"type": "record",
"name": "PaymentInitiatedEvent",
"fields": [
{"name": "eventId", "type": "string"},
{"name": "eventType", "type": "string", "default": "PAYMENT_INITIATED"},
{"name": "timestamp", "type": "long"},
{
"name": "payload",
"type": {
"type": "record",
"name": "PaymentInitiatedPayload",
"fields": [
{"name": "transactionId", "type": "string"},
{"name": "orderId", "type": "string"},
{"name": "userId", "type": "string"},
{"name": "amount", "type": "double"},
{"name": "currency", "type": "string"},
{"name": "paymentMethod", "type": "string"},
{"name": "gatewayName", "type": "string"}
]
}
},
{"name": "metadata", "type": "EventMetadata"}
]
}

// Topic: payment-completed
{
"namespace": "com.ecommerce.events.payment",
"type": "record",
"name": "PaymentCompletedEvent",
"fields": [
{"name": "eventId", "type": "string"},
{"name": "eventType", "type": "string", "default": "PAYMENT_COMPLETED"},
{"name": "timestamp", "type": "long"},
{
"name": "payload",
"type": {
"type": "record",
"name": "PaymentCompletedPayload",
"fields": [
{"name": "transactionId", "type": "string"},
{"name": "orderId", "type": "string"},
{"name": "userId", "type": "string"},
{"name": "amount", "type": "double"},
{"name": "currency", "type": "string"},
{"name": "paymentMethod", "type": "string"},
{"name": "gatewayTransactionId", "type": "string"},
{"name": "processedAt", "type": "long"}
]
}
},
{"name": "metadata", "type": "EventMetadata"}
]
}

// Topic: payment-failed
{
"namespace": "com.ecommerce.events.payment",
"type": "record",
"name": "PaymentFailedEvent",
"fields": [
{"name": "eventId", "type": "string"},
{"name": "eventType", "type": "string", "default": "PAYMENT_FAILED"},
{"name": "timestamp", "type": "long"},
{
"name": "payload",
"type": {
"type": "record",
"name": "PaymentFailedPayload",
"fields": [
{"name": "transactionId", "type": "string"},
{"name": "orderId", "type": "string"},
{"name": "userId", "type": "string"},
{"name": "amount", "type": "double"},
{"name": "paymentMethod", "type": "string"},
{"name": "failureReason", "type": "string"},
{"name": "gatewayErrorCode", "type": ["null", "string"], "default": null},
{"name": "retryable", "type": "boolean", "default": false}
]
}
},
{"name": "metadata", "type": "EventMetadata"}
]
}

// Topic: refund-initiated
{
"namespace": "com.ecommerce.events.payment",
"type": "record",
"name": "RefundInitiatedEvent",
"fields": [
{"name": "eventId", "type": "string"},
{"name": "eventType", "type": "string", "default": "REFUND_INITIATED"},
{"name": "timestamp", "type": "long"},
{
"name": "payload",
"type": {
"type": "record",
"name": "RefundInitiatedPayload",
"fields": [
{"name": "refundId", "type": "string"},
{"name": "orderId", "type": "string"},
{"name": "transactionId", "type": "string"},
{"name": "userId", "type": "string"},
{"name": "refundAmount", "type": "double"},
{"name": "reason", "type": "string"},
{"name": "initiatedBy", "type": "string"}
]
}
},
{"name": "metadata", "type": "EventMetadata"}
]
}

// Topic: refund-completed
{
"namespace": "com.ecommerce.events.payment",
"type": "record",
"name": "RefundCompletedEvent",
"fields": [
{"name": "eventId", "type": "string"},
{"name": "eventType", "type": "string", "default": "REFUND_COMPLETED"},
{"name": "timestamp", "type": "long"},
{
"name": "payload",
"type": {
"type": "record",
"name": "RefundCompletedPayload",
"fields": [
{"name": "refundId", "type": "string"},
{"name": "orderId", "type": "string"},
{"name": "transactionId", "type": "string"},
{"name": "refundAmount", "type": "double"},
{"name": "processedAt", "type": "long"}
]
}
},
{"name": "metadata", "type": "EventMetadata"}
]
}

// ============================================
// NOTIFICATION EVENTS
// ============================================

// Topic: notification-requested
{
"namespace": "com.ecommerce.events.notification",
"type": "record",
"name": "NotificationRequestedEvent",
"fields": [
{"name": "eventId", "type": "string"},
{"name": "eventType", "type": "string", "default": "NOTIFICATION_REQUESTED"},
{"name": "timestamp", "type": "long"},
{
"name": "payload",
"type": {
"type": "record",
"name": "NotificationRequestedPayload",
"fields": [
{"name": "notificationId", "type": "string"},
{"name": "userId", "type": "string"},
{"name": "channel", "type": "string"},
{"name": "recipient", "type": "string"},
{"name": "template", "type": "string"},
{"name": "subject", "type": ["null", "string"], "default": null},
{"name": "priority", "type": "string", "default": "NORMAL"},
{
"name": "data",
"type": {
"type": "map",
"values": "string"
}
}
]
}
},
{"name": "metadata", "type": "EventMetadata"}
]
}

3. OPENAPI SPECIFICATIONS 
   Let me continue with the OpenAPI specifications in the next response.
4. 4:31 PMOpenAPI Specifications (API Contracts)
3. OPENAPI SPECIFICATIONS
   User Service API
   yamlopenapi: 3.0.3
   info:
   title: User Service API
   description: Manages user authentication, authorization, and profile management
   version: 1.0.0
   contact:
   name: API Support
   email: api-support@ecommerce.com

servers:
- url: https://api.ecommerce.com/v1/users
  description: Production
- url: https://staging-api.ecommerce.com/v1/users
  description: Staging

tags:
- name: Authentication
  description: User authentication and token management
- name: Users
  description: User profile management
- name: Addresses
  description: User address management

paths:
/auth/register:
post:
tags:
- Authentication
summary: Register a new user
operationId: registerUser
requestBody:
required: true
content:
application/json:
schema:
$ref: '#/components/schemas/UserRegistrationRequest'
responses:
'201':
description: User registered successfully
content:
application/json:
schema:
$ref: '#/components/schemas/UserRegistrationResponse'
'400':
description: Invalid input
content:
application/json:
schema:
$ref: '#/components/schemas/ErrorResponse'
'409':
description: User already exists
content:
application/json:
schema:
$ref: '#/components/schemas/ErrorResponse'

/auth/login:
post:
tags:
- Authentication
summary: User login
operationId: loginUser
requestBody:
required: true
content:
application/json:
schema:
$ref: '#/components/schemas/LoginRequest'
responses:
'200':
description: Login successful
content:
application/json:
schema:
$ref: '#/components/schemas/LoginResponse'
'401':
description: Invalid credentials
content:
application/json:
schema:
$ref: '#/components/schemas/ErrorResponse'
'423':
description: Account locked
content:
application/json:
schema:
$ref: '#/components/schemas/ErrorResponse'

/auth/refresh:
post:
tags:
- Authentication
summary: Refresh access token
operationId: refreshToken
requestBody:
required: true
content:
application/json:
schema:
$ref: '#/components/schemas/RefreshTokenRequest'
responses:
'200':
description: Token refreshed successfully
content:
application/json:
schema:
$ref: '#/components/schemas/TokenResponse'
'401':
description: Invalid or expired refresh token
content:
application/json:
schema:
$ref: '#/components/schemas/ErrorResponse'

/auth/logout:
post:
tags:
- Authentication
summary: Logout user
operationId: logoutUser
security:
- bearerAuth: []
responses:
'204':
description: Logout successful
'401':
description: Unauthorized
content:
application/json:
schema:
$ref: '#/components/schemas/ErrorResponse'

/profile:
get:
tags:
- Users
summary: Get user profile
operationId: getUserProfile
security:
- bearerAuth: []
responses:
'200':
description: User profile retrieved successfully
content:
application/json:
schema:
$ref: '#/components/schemas/UserProfile'
'401':
description: Unauthorized
content:
application/json:
schema:
$ref: '#/components/schemas/ErrorResponse'

    put:
      tags:
        - Users
      summary: Update user profile
      operationId: updateUserProfile
      security:
        - bearerAuth: []
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/UpdateUserProfileRequest'
      responses:
        '200':
          description: Profile updated successfully
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/UserProfile'
        '400':
          description: Invalid input
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/ErrorResponse'
        '401':
          description: Unauthorized
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/ErrorResponse'

/addresses:
get:
tags:
- Addresses
summary: Get all user addresses
operationId: getUserAddresses
security:
- bearerAuth: []
responses:
'200':
description: Addresses retrieved successfully
content:
application/json:
schema:
type: array
items:
$ref: '#/components/schemas/Address'
'401':
description: Unauthorized
content:
application/json:
schema:
$ref: '#/components/schemas/ErrorResponse'

    post:
      tags:
        - Addresses
      summary: Add new address
      operationId: addAddress
      security:
        - bearerAuth: []
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/AddressRequest'
      responses:
        '201':
          description: Address added successfully
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/Address'
        '400':
          description: Invalid input
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/ErrorResponse'
        '401':
          description: Unauthorized
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/ErrorResponse'

/addresses/{addressId}:
get:
tags:
- Addresses
summary: Get address by ID
operationId: getAddressById
security:
- bearerAuth: []
parameters:
- name: addressId
in: path
required: true
schema:
type: string
responses:
'200':
description: Address retrieved successfully
content:
application/json:
schema:
$ref: '#/components/schemas/Address'
'404':
description: Address not found
content:
application/json:
schema:
$ref: '#/components/schemas/ErrorResponse'

    put:
      tags:
        - Addresses
      summary: Update address
      operationId: updateAddress
      security:
        - bearerAuth: []
      parameters:
        - name: addressId
          in: path
          required: true
          schema:
            type: string
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/AddressRequest'
      responses:
        '200':
          description: Address updated successfully
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/Address'
        '404':
          description: Address not found
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/ErrorResponse'

    delete:
      tags:
        - Addresses
      summary: Delete address
      operationId: deleteAddress
      security:
        - bearerAuth: []
      parameters:
        - name: addressId
          in: path
          required: true
          schema:
            type: string
      responses:
        '204':
          description: Address deleted successfully
        '404':
          description: Address not found
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/ErrorResponse'

components:
securitySchemes:
bearerAuth:
type: http
scheme: bearer
bearerFormat: JWT

schemas:
UserRegistrationRequest:
type: object
required:
- email
- password
- firstName
- lastName
properties:
email:
type: string
format: email
example: john.doe@example.com
password:
type: string
format: password
minLength: 8
example: SecurePass123!
firstName:
type: string
minLength: 2
maxLength: 100
example: John
lastName:
type: string
minLength: 2
maxLength: 100
example: Doe
phoneNumber:
type: string
pattern: '^\+?[1-9]\d{1,14}$'
example: '+1234567890'

    UserRegistrationResponse:
      type: object
      properties:
        userId:
          type: string
          example: user-123e4567-e89b-12d3-a456-426614174000
        email:
          type: string
          example: john.doe@example.com
        message:
          type: string
          example: Registration successful. Please verify your email.

    LoginRequest:
      type: object
      required:
        - email
        - password
      properties:
        email:
          type: string
          format: email
          example: john.doe@example.com
        password:
          type: string
          format: password
          example: SecurePass123!
        rememberMe:
          type: boolean
          default: false

    LoginResponse:
      type: object
      properties:
        accessToken:
          type: string
          example: eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
        refreshToken:
          type: string
          example: refresh_abc123xyz
        tokenType:
          type: string
          example: Bearer
        expiresIn:
          type: integer
          example: 3600
        user:
          $ref: '#/components/schemas/UserProfile'

    RefreshTokenRequest:
      type: object
      required:
        - refreshToken
      properties:
        refreshToken:
          type: string
          example: refresh_abc123xyz

    TokenResponse:
      type: object
      properties:
        accessToken:
          type: string
          example: eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
        tokenType:
          type: string
          example: Bearer
        expiresIn:
          type: integer
          example: 3600

    UserProfile:
      type: object
      properties:
        userId:
          type: string
          example: user-123e4567-e89b-12d3-a456-426614174000
        email:
          type: string
          example: john.doe@example.com
        firstName:
          type: string
          example: John
        lastName:
          type: string
          example: Doe
        phoneNumber:
          type: string
          example: '+1234567890'
        emailVerified:
          type: boolean
          example: true
        phoneVerified:
          type: boolean
          example: false
        status:
          type: string
          enum: [ACTIVE, INACTIVE, SUSPENDED, DELETED]
          example: ACTIVE
        createdAt:
          type: string
          format: date-time
          example: '2024-01-15T10:30:00Z'
        lastLoginAt:
          type: string
          format: date-time
          example: '2024-02-14T08:15:00Z'

    UpdateUserProfileRequest:
      type: object
      properties:
        firstName:
          type: string
          example: John
        lastName:
          type: string
          example: Doe
        phoneNumber:
          type: string
          example: '+1234567890'

    Address:
      type: object
      properties:
        addressId:
          type: string
          example: addr-123e4567-e89b-12d3-a456-426614174000
        addressType:
          type: string
          enum: [SHIPPING, BILLING, BOTH]
          example: SHIPPING
        isDefault:
          type: boolean
          example: true
        fullName:
          type: string
          example: John Doe
        phoneNumber:
          type: string
          example: '+1234567890'
        addressLine1:
          type: string
          example: 123 Main Street
        addressLine2:
          type: string
          example: Apt 4B
        city:
          type: string
          example: New York
        state:
          type: string
          example: NY
        postalCode:
          type: string
          example: '10001'
        country:
          type: string
          example: USA
        landmark:
          type: string
          example: Near Central Park
        latitude:
          type: number
          format: double
          example: 40.7589
        longitude:
          type: number
          format: double
          example: -73.9851

    AddressRequest:
      type: object
      required:
        - fullName
        - phoneNumber
        - addressLine1
        - city
        - state
        - postalCode
        - country
      properties:
        addressType:
          type: string
          enum: [SHIPPING, BILLING, BOTH]
          example: SHIPPING
        isDefault:
          type: boolean
          example: false
        fullName:
          type: string
          example: John Doe
        phoneNumber:
          type: string
          example: '+1234567890'
        addressLine1:
          type: string
          example: 123 Main Street
        addressLine2:
          type: string
          example: Apt 4B
        city:
          type: string
          example: New York
        state:
          type: string
          example: NY
        postalCode:
          type: string
          example: '10001'
        country:
          type: string
          example: USA
        landmark:
          type: string
          example: Near Central Park

    ErrorResponse:
      type: object
      properties:
        timestamp:
          type: string
          format: date-time
          example: '2024-02-14T10:30:00Z'
        status:
          type: integer
          example: 400
        error:
          type: string
          example: Bad Request
        message:
          type: string
          example: Invalid input provided
        path:
          type: string
          example: /v1/users/auth/register
        errors:
          type: array
          items:
            type: object
            properties:
              field:
                type: string
                example: email
              message:
                type: string
                example: Email is already registered

Catalog Service API
yamlopenapi: 3.0.3
info:
title: Catalog Service API
description: Manages product catalog, categories, and search
version: 1.0.0

servers:
- url: https://api.ecommerce.com/v1/catalog
  description: Production

tags:
- name: Products
  description: Product management
- name: Categories
  description: Category management
- name: Search
  description: Product search

paths:
/products:
get:
tags:
- Products
summary: Get products with pagination and filters
operationId: getProducts
parameters:
- name: page
in: query
schema:
type: integer
default: 0
minimum: 0
description: Page number
- name: size
in: query
schema:
type: integer
default: 20
minimum: 1
maximum: 100
description: Page size
- name: categoryId
in: query
schema:
type: string
description: Filter by category ID
- name: brandId
in: query
schema:
type: string
description: Filter by brand ID
- name: minPrice
in: query
schema:
type: number
format: double
description: Minimum price filter
- name: maxPrice
in: query
schema:
type: number
format: double
description: Maximum price filter
- name: status
in: query
schema:
type: string
enum: [ACTIVE, INACTIVE, DISCONTINUED, OUT_OF_STOCK]
description: Filter by status
- name: sort
in: query
schema:
type: string
enum: [price_asc, price_desc, rating_desc, newest, popular]
default: newest
description: Sort order
responses:
'200':
description: Products retrieved successfully
content:
application/json:
schema:
$ref: '#/components/schemas/ProductPage'

    post:
      tags:
        - Products
      summary: Create new product (Admin only)
      operationId: createProduct
      security:
        - bearerAuth: []
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/CreateProductRequest'
      responses:
        '201':
          description: Product created successfully
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/Product'
        '400':
          description: Invalid input
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/ErrorResponse'
        '401':
          description: Unauthorized
        '403':
          description: Forbidden

/products/{productId}:
get:
tags:
- Products
summary: Get product by ID
operationId: getProductById
parameters:
- name: productId
in: path
required: true
schema:
type: string
responses:
'200':
description: Product retrieved successfully
content:
application/json:
schema:
$ref: '#/components/schemas/ProductDetail'
'404':
description: Product not found
content:
application/json:
schema:
$ref: '#/components/schemas/ErrorResponse'

    put:
      tags:
        - Products
      summary: Update product (Admin only)
      operationId: updateProduct
      security:
        - bearerAuth: []
      parameters:
        - name: productId
          in: path
          required: true
          schema:
            type: string
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/UpdateProductRequest'
      responses:
        '200':
          description: Product updated successfully
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/Product'
        '404':
          description: Product not found

    delete:
      tags:
        - Products
      summary: Delete product (Admin only)
      operationId: deleteProduct
      security:
        - bearerAuth: []
      parameters:
        - name: productId
          in: path
          required: true
          schema:
            type: string
      responses:
        '204':
          description: Product deleted successfully
        '404':
          description: Product not found

/categories:
get:
tags:
- Categories
summary: Get all categories
operationId: getCategories
parameters:
- name: level
in: query
schema:
type: integer
description: Filter by category level
- name: parentId
in: query
schema:
type: string
description: Filter by parent category ID
responses:
'200':
description: Categories retrieved successfully
content:
application/json:
schema:
type: array
items:
$ref: '#/components/schemas/Category'

    post:
      tags:
        - Categories
      summary: Create new category (Admin only)
      operationId: createCategory
      security:
        - bearerAuth: []
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/CreateCategoryRequest'
      responses:
        '201':
          description: Category created successfully
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/Category'

/search:
get:
tags:
- Search
summary: Search products
operationId: searchProducts
parameters:
- name: q
in: query
required: true
schema:
type: string
description: Search query
- name: page
in: query
schema:
type: integer
default: 0
- name: size
in: query
schema:
type: integer
default: 20
- name: filters
in: query
schema:
type: string
description: JSON string of filters
responses:
'200':
description: Search results
content:
application/json:
schema:
$ref: '#/components/schemas/SearchResults'

components:
securitySchemes:
bearerAuth:
type: http
scheme: bearer
bearerFormat: JWT

schemas:
Product:
type: object
properties:
productId:
type: string
example: prod-123e4567-e89b-12d3-a456-426614174000
sku:
type: string
example: SKU-IPHONE-15-PRO-256GB
name:
type: string
example: iPhone 15 Pro 256GB
shortDescription:
type: string
example: Latest flagship smartphone from Apple
category:
$ref: '#/components/schemas/CategoryInfo'
brand:
$ref: '#/components/schemas/BrandInfo'
pricing:
$ref: '#/components/schemas/Pricing'
images:
type: array
items:
$ref: '#/components/schemas/Image'
rating:
$ref: '#/components/schemas/Rating'
status:
type: string
enum: [ACTIVE, INACTIVE, DISCONTINUED, OUT_OF_STOCK]
example: ACTIVE
createdAt:
type: string
format: date-time

    ProductDetail:
      allOf:
        - $ref: '#/components/schemas/Product'
        - type: object
          properties:
            description:
              type: string
              example: Detailed product description...
            specifications:
              type: object
              additionalProperties: true
              example:
                display: 6.1-inch Super Retina XDR
                processor: A17 Pro chip
                camera: 48MP Main camera
            variants:
              type: array
              items:
                $ref: '#/components/schemas/ProductVariant'
            dimensions:
              $ref: '#/components/schemas/Dimensions'
            seo:
              $ref: '#/components/schemas/SEO'

    CreateProductRequest:
      type: object
      required:
        - sku
        - name
        - categoryId
        - basePrice
        - currency
      properties:
        sku:
          type: string
        name:
          type: string
        shortDescription:
          type: string
        description:
          type: string
        categoryId:
          type: string
        brandId:
          type: string
        basePrice:
          type: number
          format: double
        sellingPrice:
          type: number
          format: double
        currency:
          type: string
          default: USD
        specifications:
          type: object
        images:
          type: array
          items:
            type: object
            properties:
              url:
                type: string
              altText:
                type: string
              isPrimary:
                type: boolean

    UpdateProductRequest:
      type: object
      properties:
        name:
          type: string
        shortDescription:
          type: string
        description:
          type: string
        sellingPrice:
          type: number
          format: double
        status:
          type: string
        specifications:
          type: object

    CategoryInfo:
      type: object
      properties:
        categoryId:
          type: string
        categoryName:
          type: string
        subcategory:
          type: string
        tags:
          type: array
          items:
            type: string

    BrandInfo:
      type: object
      properties:
        brandId:
          type: string
        brandName:
          type: string

    Pricing:
      type: object
      properties:
        currency:
          type: string
          example: USD
        basePrice:
          type: number
          format: double
          example: 1099.99
        sellingPrice:
          type: number
          format: double
          example: 999.99
        discount:
          $ref: '#/components/schemas/Discount'
        taxRate:
          type: number
          format: double
          example: 0.08

    Discount:
      type: object
      properties:
        type:
          type: string
          enum: [PERCENTAGE, FIXED]
        value:
          type: number
          format: double
        validFrom:
          type: string
          format: date-time
        validTo:
          type: string
          format: date-time

    Image:
      type: object
      properties:
        url:
          type: string
          example: https://cdn.ecommerce.com/images/iphone15pro.jpg
        altText:
          type: string
        isPrimary:
          type: boolean
        order:
          type: integer

    Rating:
      type: object
      properties:
        average:
          type: number
          format: double
          example: 4.5
        count:
          type: integer
          example: 1250
        distribution:
          type: object
          properties:
            oneStar:
              type: integer
            twoStar:
              type: integer
            threeStar:
              type: integer
            fourStar:
              type: integer
            fiveStar:
              type: integer

    ProductVariant:
      type: object
      properties:
        variantId:
          type: string
        sku:
          type: string
        attributes:
          type: object
          example:
            color: Space Black
            storage: 256GB
        pricing:
          $ref: '#/components/schemas/Pricing'
        images:
          type: array
          items:
            $ref: '#/components/schemas/Image'

    Dimensions:
      type: object
      properties:
        weight:
          type: number
          format: double
        weightUnit:
          type: string
          enum: [kg, lb, g]
        length:
          type: number
          format: double
        width:
          type: number
          format: double
        height:
          type: number
          format: double
        dimensionUnit:
          type: string
          enum: [cm, inch, m]

    SEO:
      type: object
      properties:
        metaTitle:
          type: string
        metaDescription:
          type: string
        keywords:
          type: array
          items:
            type: string
        slug:
          type: string

    Category:
      type: object
      properties:
        categoryId:
          type: string
        name:
          type: string
        slug:
          type: string
        description:
          type: string
        parentCategoryId:
          type: string
        level:
          type: integer
        icon:
          type: string
        imageUrl:
          type: string
        isActive:
          type: boolean

    CreateCategoryRequest:
      type: object
      required:
        - name
        - level
      properties:
        name:
          type: string
        slug:
          type: string
        description:
          type: string
        parentCategoryId:
          type: string
        level:
          type: integer
        icon:
          type: string
        imageUrl:
          type: string

    ProductPage:
      type: object
      properties:
        content:
          type: array
          items:
            $ref: '#/components/schemas/Product'
        page:
          type: integer
        size:
          type: integer
        totalElements:
          type: integer
        totalPages:
          type: integer
        first:
          type: boolean
        last:
          type: boolean

    SearchResults:
      type: object
      properties:
        query:
          type: string
        results:
          type: array
          items:
            $ref: '#/components/schemas/Product'
        totalResults:
          type: integer
        page:
          type: integer
        size:
          type: integer
        facets:
          type: object
          additionalProperties:
            type: array
            items:
              type: object
              properties:
                value:
                  type: string
                count:
                  type: integer

    ErrorResponse:
      type: object
      properties:
        timestamp:
          type: string
          format: date-time
        status:
          type: integer
        error:
          type: string
        message:
          type: string
        path:
          type: string

Cart Service API
yamlopenapi: 3.0.3
info:
title: Cart Service API
description: Manages shopping cart operations
version: 1.0.0

servers:
- url: https://api.ecommerce.com/v1/cart
  description: Production

tags:
- name: Cart
  description: Shopping cart operations

paths:
/cart:
get:
tags:
- Cart
summary: Get user's cart
operationId: getCart
security:
- bearerAuth: []
responses:
'200':
description: Cart retrieved successfully
content:
application/json:
schema:
$ref: '#/components/schemas/Cart'
'404':
description: Cart not found
content:
application/json:
schema:
$ref: '#/components/schemas/ErrorResponse'

    delete:
      tags:
        - Cart
      summary: Clear cart
      operationId: clearCart
      security:
        - bearerAuth: []
      responses:
        '204':
          description: Cart cleared successfully

/cart/items:
post:
tags:
- Cart
summary: Add item to cart
operationId: addItemToCart
security:
- bearerAuth: []
requestBody:
required: true
content:
application/json:
schema:
$ref: '#/components/schemas/AddCartItemRequest'
responses:
'200':
description: Item added to cart successfully
content:
application/json:
schema:
$ref: '#/components/schemas/Cart'
'400':
description: Invalid request
content:
application/json:
schema:
$ref: '#/components/schemas/ErrorResponse'
'404':
description: Product not found or out of stock

/cart/items/{itemId}:
put:
tags:
- Cart
summary: Update cart item quantity
operationId: updateCartItem
security:
- bearerAuth: []
parameters:
- name: itemId
in: path
required: true
schema:
type: string
requestBody:
required: true
content:
application/json:
schema:
$ref: '#/components/schemas/UpdateCartItemRequest'
responses:
'200':
description: Cart item updated successfully
content:
application/json:
schema:
$ref: '#/components/schemas/Cart'
'404':
description: Item not found in cart

    delete:
      tags:
        - Cart
      summary: Remove item from cart
      operationId: removeCartItem
      security:
        - bearerAuth: []
      parameters:
        - name: itemId
          in: path
          required: true
          schema:
            type: string
      responses:
        '200':
          description: Item removed successfully
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/Cart'
        '404':
          description: Item not found in cart

/cart/validate:
post:
tags:
- Cart
summary: Validate cart before checkout
operationId: validateCart
security:
- bearerAuth: []
responses:
'200':
description: Cart validation result
content:
application/json:
schema:
$ref: '#/components/schemas/CartValidationResponse'

components:
securitySchemes:
bearerAuth:
type: http
scheme: bearer
bearerFormat: JWT

schemas:
Cart:
type: object
properties:
cartId:
type: string
example: cart-123e4567-e89b-12d3-a456-426614174000
userId:
type: string
example: user-123e4567-e89b-12d3-a456-426614174000
items:
type: array
items:
$ref: '#/components/schemas/CartItem'
subtotal:
type: number
format: double
example: 1999.98
totalItems:
type: integer
example: 2
currency:
type: string
example: USD
createdAt:
type: string
format: date-time
updatedAt:
type: string
format: date-time

    CartItem:
      type: object
      properties:
        itemId:
          type: string
          example: item-123e4567
        productId:
          type: string
          example: prod-123e4567-e89b-12d3-a456-426614174000
        variantId:
          type: string
        sku:
          type: string
          example: SKU-IPHONE-15-PRO-256GB
        productName:
          type: string
          example: iPhone 15 Pro 256GB
        productImage:
          type: string
          example: https://cdn.ecommerce.com/images/iphone15pro.jpg
        quantity:
          type: integer
          example: 2
          minimum: 1
        unitPrice:
          type: number
          format: double
          example: 999.99
        totalPrice:
          type: number
          format: double
          example: 1999.98
        availability:
          type: boolean
          example: true
        maxQuantity:
          type: integer
          example: 10
        addedAt:
          type: string
          format: date-time

    AddCartItemRequest:
      type: object
      required:
        - productId
        - quantity
      properties:
        productId:
          type: string
        variantId:
          type: string
        quantity:
          type: integer
          minimum: 1
          example: 1

    UpdateCartItemRequest:
      type: object
      required:
        - quantity
      properties:
        quantity:
          type: integer
          minimum: 1
          example: 3

    CartValidationResponse:
      type: object
      properties:
        valid:
          type: boolean
          example: true
        errors:
          type: array
          items:
            type: object
            properties:
              itemId:
                type: string
              productId:
                type: string
              errorType:
                type: string
                enum: [OUT_OF_STOCK, PRICE_CHANGED, PRODUCT_UNAVAILABLE, QUANTITY_EXCEEDED]
              message:
                type: string
        warnings:
          type: array
          items:
            type: object
            properties:
              itemId:
                type: string
              warningType:
                type: string
              message:
                type: string

    ErrorResponse:
      type: object
      properties:
        timestamp:
          type: string
          format: date-time
        status:
          type: integer
        error:
          type: string
        message:
          type: string
        path:
          type: string

Order Service API
yamlopenapi: 3.0.3
info:
title: Order Service API
description: Manages order placement, tracking, and history
version: 1.0.0

servers:
- url: https://api.ecommerce.com/v1/orders
  description: Production

tags:
- name: Orders
  description: Order management operations

paths:
/orders:
get:
tags:
- Orders
summary: Get user's order history
operationId: getOrders
security:
- bearerAuth: []
parameters:
- name: page
in: query
schema:
type: integer
default: 0
- name: size
in: query
schema:
type: integer
default: 20
- name: status
in: query
schema:
type: string
enum: [PENDING, CONFIRMED, PROCESSING, SHIPPED, DELIVERED, CANCELLED, FAILED, REFUNDED, RETURNED]
- name: startDate
in: query
schema:
type: string
format: date
- name: endDate
in: query
schema:
type: string
format: date
responses:
'200':
description: Orders retrieved successfully
content:
application/json:
schema:
$ref: '#/components/schemas/OrderPage'

/orders/{orderId}:
get:
tags:
- Orders
summary: Get order details by ID
operationId: getOrderById
security:
- bearerAuth: []
parameters:
- name: orderId
in: path
required: true
schema:
type: string
responses:
'200':
description: Order retrieved successfully
content:
application/json:
schema:
$ref: '#/components/schemas/OrderDetail'
'404':
description: Order not found
content:
application/json:
schema:
$ref: '#/components/schemas/ErrorResponse'

/orders/{orderId}/cancel:
post:
tags:
- Orders
summary: Cancel order
operationId: cancelOrder
security:
- bearerAuth: []
parameters:
- name: orderId
in: path
required: true
schema:
type: string
requestBody:
required: true
content:
application/json:
schema:
$ref: '#/components/schemas/CancelOrderRequest'
responses:
'200':
description: Order cancelled successfully
content:
application/json:
schema:
$ref: '#/components/schemas/Order'
'400':
description: Order cannot be cancelled
content:
application/json:
schema:
$ref: '#/components/schemas/ErrorResponse'

/orders/{orderId}/tracking:
get:
tags:
- Orders
summary: Get order tracking information
operationId: getOrderTracking
security:
- bearerAuth: []
parameters:
- name: orderId
in: path
required: true
schema:
type: string
responses:
'200':
description: Tracking information retrieved successfully
content:
application/json:
schema:
$ref: '#/components/schemas/OrderTracking'
'404':
description: Order or tracking not found

components:
securitySchemes:
bearerAuth:
type: http
scheme: bearer
bearerFormat: JWT

schemas:
Order:
type: object
properties:
orderId:
type: string
example: ord-123e4567-e89b-12d3-a456-426614174000
orderNumber:
type: string
example: ORD-2024-000123
status:
type: string
enum: [PENDING, CONFIRMED, PROCESSING, SHIPPED, DELIVERED, CANCELLED, FAILED, REFUNDED, RETURNED]
paymentStatus:
type: string
enum: [PENDING, PAID, FAILED, REFUNDED, PARTIALLY_REFUNDED]
subtotal:
type: number
format: double
taxAmount:
type: number
format: double
shippingCost:
type: number
format: double
discountAmount:
type: number
format: double
totalAmount:
type: number
format: double
currency:
type: string
createdAt:
type: string
format: date-time
confirmedAt:
type: string
format: date-time
estimatedDelivery:
type: string
format: date

    OrderDetail:
      allOf:
        - $ref: '#/components/schemas/Order'
        - type: object
          properties:
            items:
              type: array
              items:
                $ref: '#/components/schemas/OrderItem'
            shippingAddress:
              $ref: '#/components/schemas/Address'
            billingAddress:
              $ref: '#/components/schemas/Address'
            paymentDetails:
              $ref: '#/components/schemas/PaymentDetails'
            statusHistory:
              type: array
              items:
                $ref: '#/components/schemas/StatusHistory'

    OrderItem:
      type: object
      properties:
        orderItemId:
          type: string
        productId:
          type: string
        sku:
          type: string
        productName:
          type: string
        productImage:
          type: string
        quantity:
          type: integer
        unitPrice:
          type: number
          format: double
        totalPrice:
          type: number
          format: double
        taxAmount:
          type: number
          format: double
        discountAmount:
          type: number
          format: double

    Address:
      type: object
      properties:
        fullName:
          type: string
        phoneNumber:
          type: string
        addressLine1:
          type: string
        addressLine2:
          type: string
        city:
          type: string
        state:
          type: string
        postalCode:
          type: string
        country:
          type: string

    PaymentDetails:
      type: object
      properties:
        paymentMethod:
          type: string
        last4Digits:
          type: string
        transactionId:
          type: string
        gatewayName:
          type: string
        processedAt:
          type: string
          format: date-time

    StatusHistory:
      type: object
      properties:
        status:
          type: string
        timestamp:
          type: string
          format: date-time
        notes:
          type: string

    OrderTracking:
      type: object
      properties:
        orderId:
          type: string
        orderNumber:
          type: string
        status:
          type: string
        shipmentId:
          type: string
        trackingNumber:
          type: string
        carrier:
          type: string
        trackingUrl:
          type: string
        estimatedDelivery:
          type: string
          format: date-time
        timeline:
          type: array
          items:
            type: object
            properties:
              status:
                type: string
              location:
                type: string
              timestamp:
                type: string
                format: date-time
              description:
                type: string

    CancelOrderRequest:
      type: object
      required:
        - reason
      properties:
        reason:
          type: string
          example: Changed my mind
        additionalNotes:
          type: string

    OrderPage:
      type: object
      properties:
        content:
          type: array
          items:
            $ref: '#/components/schemas/Order'
        page:
          type: integer
        size:
          type: integer
        totalElements:
          type: integer
        totalPages:
          type: integer

    ErrorResponse:
      type: object
      properties:
        timestamp:
          type: string
          format: date-time
        status:
          type: integer
        error:
          type: string
        message:
          type: string
        path:
          type: string

Checkout Service API
yamlopenapi: 3.0.3
info:
title: Checkout Service API
description: Handles checkout process and order placement
version: 1.0.0

servers:
- url: https://api.ecommerce.com/v1/checkout
  description: Production

tags:
- name: Checkout
  description: Checkout operations

paths:
/checkout/initiate:
post:
tags:
- Checkout
summary: Initiate checkout process
operationId: initiateCheckout
security:
- bearerAuth: []
responses:
'200':
description: Checkout initiated successfully
content:
application/json:
schema:
$ref: '#/components/schemas/CheckoutSession'
'400':
description: Cart is empty or invalid
content:
application/json:
schema:
$ref: '#/components/schemas/ErrorResponse'

/checkout/calculate:
post:
tags:
- Checkout
summary: Calculate order total with shipping and taxes
operationId: calculateOrderTotal
security:
- bearerAuth: []
requestBody:
required: true
content:
application/json:
schema:
$ref: '#/components/schemas/CalculateTotalRequest'
responses:
'200':
description: Total calculated successfully
content:
application/json:
schema:
$ref: '#/components/schemas/OrderCalculation'

/checkout/place-order:
post:
tags:
- Checkout
summary: Place order
operationId: placeOrder
security:
- bearerAuth: []
requestBody:
required: true
content:
application/json:
schema:
$ref: '#/components/schemas/PlaceOrderRequest'
responses:
'201':
description: Order placed successfully
content:
application/json:
schema:
$ref: '#/components/schemas/PlaceOrderResponse'
'400':
description: Invalid request or payment failed
content:
application/json:
schema:
$ref: '#/components/schemas/ErrorResponse'
'409':
description: Inventory conflict
content:
application/json:
schema:
$ref: '#/components/schemas/ErrorResponse'

components:
securitySchemes:
bearerAuth:
type: http
scheme: bearer
bearerFormat: JWT

schemas:
CheckoutSession:
type: object
properties:
sessionId:
type: string
cartId:
type: string
items:
type: array
items:
type: object
availablePaymentMethods:
type: array
items:
type: string
availableShippingMethods:
type: array
items:
$ref: '#/components/schemas/ShippingMethod'
expiresAt:
type: string
format: date-time

    CalculateTotalRequest:
      type: object
      required:
        - shippingAddressId
      properties:
        shippingAddressId:
          type: string
        shippingMethodId:
          type: string
        couponCode:
          type: string

    OrderCalculation:
      type: object
      properties:
        subtotal:
          type: number
          format: double
        shippingCost:
          type: number
          format: double
        taxAmount:
          type: number
          format: double
        discountAmount:
          type: number
          format: double
        totalAmount:
          type: number
          format: double
        currency:
          type: string
        breakdown:
          type: object
          properties:
            items:
              type: array
              items:
                type: object
            taxes:
              type: array
              items:
                type: object
            discounts:
              type: array
              items:
                type: object

    PlaceOrderRequest:
      type: object
      required:
        - shippingAddressId
        - paymentMethod
        - paymentDetails
      properties:
        shippingAddressId:
          type: string
        billingAddressId:
          type: string
        sameAsShipping:
          type: boolean
          default: true
        shippingMethodId:
          type: string
        paymentMethod:
          type: string
          enum: [CREDIT_CARD, DEBIT_CARD, UPI, NET_BANKING, WALLET, COD, PAYPAL, STRIPE]
        paymentDetails:
          type: object
          properties:
            cardToken:
              type: string
            saveCard:
              type: boolean
        couponCode:
          type: string
        specialInstructions:
          type: string

    PlaceOrderResponse:
      type: object
      properties:
        orderId:
          type: string
        orderNumber:
          type: string
        status:
          type: string
        paymentStatus:
          type: string
        totalAmount:
          type: number
          format: double
        estimatedDelivery:
          type: string
          format: date
        trackingUrl:
          type: string

    ShippingMethod:
      type: object
      properties:
        methodId:
          type: string
        name:
          type: string
        description:
          type: string
        estimatedDays:
          type: integer
        cost:
          type: number
          format: double

    ErrorResponse:
      type: object
      properties:
        timestamp:
          type: string
          format: date-time
        status:
          type: integer
        error:
          type: string
        message:
          type: string
        path:
          type: string

Inventory Service API
yamlopenapi: 3.0.3
info:
title: Inventory Service API
description: Manages inventory and stock levels
version: 1.0.0

servers:
- url: https://api.ecommerce.com/v1/inventory
  description: Production

tags:
- name: Inventory
  description: Inventory operations

paths:
/inventory/products/{productId}:
get:
tags:
- Inventory
summary: Get inventory for a product
operationId: getInventory
parameters:
- name: productId
in: path
required: true
schema:
type: string
responses:
'200':
description: Inventory retrieved successfully
content:
application/json:
schema:
$ref: '#/components/schemas/Inventory'

/inventory/check-availability:
post:
tags:
- Inventory
summary: Check availability for multiple products
operationId: checkAvailability
requestBody:
required: true
content:
application/json:
schema:
$ref: '#/components/schemas/AvailabilityCheckRequest'
responses:
'200':
description: Availability checked successfully
content:
application/json:
schema:
type: array
items:
$ref: '#/components/schemas/ProductAvailability'

/inventory/reserve:
post:
tags:
- Inventory
summary: Reserve stock (internal use)
operationId: reserveStock
security:
- bearerAuth: []
requestBody:
required: true
content:
application/json:
schema:
$ref: '#/components/schemas/ReserveStockRequest'
responses:
'200':
description: Stock reserved successfully
content:
application/json:
schema:
$ref: '#/components/schemas/ReservationResponse'
'409':
description: Insufficient stock
content:
application/json:
schema:
$ref: '#/components/schemas/ErrorResponse'

/inventory/release:
post:
tags:
- Inventory
summary: Release stock reservation (internal use)
operationId: releaseStock
security:
- bearerAuth: []
requestBody:
required: true
content:
application/json:
schema:
$ref: '#/components/schemas/ReleaseStockRequest'
responses:
'204':
description: Stock released successfully

components:
securitySchemes:
bearerAuth:
type: http
scheme: bearer
bearerFormat: JWT

schemas:
Inventory:
type: object
properties:
productId:
type: string
sku:
type: string
totalStock:
type: integer
availableStock:
type: integer
reservedStock:
type: integer
soldStock:
type: integer
warehouseId:
type: string
lastRestockedAt:
type: string
format: date-time
updatedAt:
type: string
format: date-time

    AvailabilityCheckRequest:
      type: object
      properties:
        items:
          type: array
          items:
            type: object
            properties:
              productId:
                type: string
              quantity:
                type: integer

    ProductAvailability:
      type: object
      properties:
        productId:
          type: string
        sku:
          type: string
        available:
          type: boolean
        availableQuantity:
          type: integer
        requestedQuantity:
          type: integer

    ReserveStockRequest:
      type: object
      required:
        - items
        - userId
      properties:
        items:
          type: array
          items:
            type: object
            properties:
              productId:
                type: string
              quantity:
                type: integer
        userId:
          type: string
        orderId:
          type: string
        expiresInMinutes:
          type: integer
          default: 10

    ReservationResponse:
      type: object
      properties:
        reservationId:
          type: string
        items:
          type: array
          items:
            type: object
            properties:
              productId:
                type: string
              quantity:
                type: integer
              status:
                type: string
                enum: [RESERVED, INSUFFICIENT_STOCK]
        expiresAt:
          type: string
          format: date-time

    ReleaseStockRequest:
      type: object
      required:
        - reservationId
      properties:
        reservationId:
          type: string
        reason:
          type: string

    ErrorResponse:
      type: object
      properties:
        timestamp:
          type: string
          format: date-time
        status:
          type: integer
        error:
          type: string
        message:
          type: string
        path:
          type: string

