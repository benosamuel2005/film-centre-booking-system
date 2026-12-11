
# 🎬 Film Centre Booking and Management System

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-Backend-brightgreen)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Database-blue)
![Thymeleaf](https://img.shields.io/badge/Thymeleaf-Frontend-green)
![Bootstrap](https://img.shields.io/badge/Bootstrap-5-purple)
![Spring Security](https://img.shields.io/badge/Spring%20Security-Authentication-green)
![Maven](https://img.shields.io/badge/Maven-Build-red)
![Status](https://img.shields.io/badge/Status-Academic%20Submission-success)

A comprehensive full-stack web application designed to manage film centres, cinema screenings, studio rentals, equipment rentals, memberships, customer reservations and administrative operations through a centralised digital platform.

Developed as part of the **Advanced Web Development CA1 Individual Practical Assessment (100%)** for the **BSc (Honours) in Computing at Dublin Business School, Ireland**.

---

## 📑 Table of Contents

- Project Overview
- Project Objectives
- User Roles
- Customer Features
- Venue Owner Features
- Administrator Features
- Payment and Invoice Management
- Technology Stack
- System Architecture
- Database Design
- CRUD Operations
- REST API and HTTP Requests
- Security and Authentication
- Validation and Business Logic
- Project Structure
- Installation and Setup
- Application Demonstration
- Testing
- Git and Version Control
- Project Outcomes
- Limitations
- Future Enhancements
- Academic Information
- Author

---

## 📌 Project Overview

The Film Centre Booking and Management System provides an integrated digital platform connecting customers, film centres, venue owners and platform administrators.

The system combines cinema ticket reservations, studio rentals, equipment rentals, membership subscriptions, payment workflows, customer account management and administrative operations within a relational database-driven web application.

The application is developed using Java Spring Boot and follows a layered architecture that separates frontend presentation, backend business logic, database access and security responsibilities.

The platform is designed to demonstrate how modern web development technologies can be applied to a realistic film and entertainment industry business environment.

---

## 🎯 Project Objectives

The primary objectives of this project are to:

- Develop a functional full-stack web application using Java Spring Boot.
- Implement a centralised multi-venue booking platform.
- Provide an accessible and responsive customer interface.
- Manage cinema screenings and seat reservations.
- Support studio and equipment rental workflows.
- Implement customer accounts and membership subscriptions.
- Provide administrative management functionality.
- Integrate a PostgreSQL relational database.
- Demonstrate CRUD operations.
- Implement authentication and role-based authorisation.
- Apply server-side validation and business rules.
- Maintain structured application data through entity relationships.
- Demonstrate professional Git and GitHub version control practices.

---

## 👥 User Roles

The application is designed around three main user roles.

| User Role | Primary Responsibilities |
|---|---|
| Customer | Browse services, reserve cinema tickets, rent studios and equipment, manage memberships and view personal bookings |
| Venue Owner | Manage venue-related resources, reservations and operational activities |
| Administrator | Manage platform operations, movies, screenings, customers, bookings, reports and audit records |

Access to protected functionality is controlled through Spring Security and application-level authorisation.

---

## 🎟️ Customer Features

### 1. Cinema Booking Management

- Browse available movies.
- View movie information and descriptions.
- Browse multiple cinema venues.
- View available screenings and screening schedules.
- Select screening dates and times.
- Interactive cinema seat selection.
- Seat availability management.
- Ticket reservation and booking confirmation.
- Booking expiration management.
- Booking cancellation workflows.
- Digital invoice management.

### 2. Studio and Room Rentals

- Browse available production studios and rooms.
- View studio information and capacity.
- Select rental dates and times.
- Hourly and daily rental options.
- Rental availability validation.
- Capacity validation.
- Studio rental reservations.
- Rental booking management.
- Rental payment workflows.

### 3. Equipment Rental Management

- Browse filmmaking and production equipment.
- View equipment categories.
- Select equipment and rental quantities.
- Equipment availability management.
- Hourly and daily rental options.
- Equipment reservation management.
- Equipment collection and return workflows.
- Overdue rental tracking.
- Equipment rental payment management.

### 4. Membership Management

- Platform-wide membership plans.
- Venue-specific membership plans.
- Monthly and annual subscription options.
- Membership activation management.
- Membership expiration management.
- Service-specific membership discounts.
- Membership payment management.
- Membership invoice management.

### 5. Customer Account Management

- Customer registration.
- Customer authentication.
- Secure password hashing.
- Personalised customer dashboard.
- Customer profile management.
- Cinema booking history.
- Studio rental history.
- Equipment rental history.
- Membership management.
- Access to personal reservation information.

---

## 🏢 Venue Owner Features

The venue owner functionality supports the management of venue-related resources and operations.

- Multi-venue management.
- Venue-specific access control.
- Venue information management.
- Room and studio management.
- Screening and reservation management.
- Equipment management.
- Rental management.
- Venue-related operational activities.

Venue management access is controlled through application security and ownership-related business rules.

---

## 🛡️ Administrator Features

The administrative section provides centralised management of platform activities.

### Admin Dashboard

- Centralised administrative interface.
- Navigation between administrative modules.
- Overview of platform activities.
- Access to operational and reporting sections.

### Movie Management

- View and manage movie records.
- Movie information management.
- Movie search and filtering.
- Movie-related administrative operations.

### Screening Management

- View and manage cinema screenings.
- Screening schedule management.
- Movie and room associations.
- Screening-related administrative operations.

### Customer Management

- View customer records.
- Customer search and management.
- Access customer-related booking information.
- Customer-related administrative operations.

### Booking Management

- View and manage booking records.
- Review reservation information.
- Monitor booking activities.
- Booking-related administrative operations.

### Venue Management

- Access venue management functionality.
- Manage venue-related platform operations.
- Support multi-venue administration.

### Operations Management

- Centralised operational management.
- Review service-related activities.
- Monitor booking and rental operations.

### Reports and Analytics

- Dedicated administrative reporting section.
- Review application and operational information.
- Support administrative decision-making.

### Audit Log Management

- Dedicated audit log repository and service.
- Administrative audit log interface.
- Review recorded application activities.
- Support accountability and operational monitoring.

---

## 💳 Payment and Invoice Management

The application includes payment and invoice workflows associated with its booking and membership services.

- Simulated debit and credit card payments.
- Cinema booking payment management.
- Studio rental payment management.
- Equipment rental payment management.
- Membership payment management.
- Payment method management.
- Payment status tracking.
- Digital invoice generation.
- Cancellation and refund workflows.

> **Important:** Payment processing is simulated for academic demonstration purposes. The application is not connected to a live payment gateway and is not intended to process real financial transactions.

---

## 🛠️ Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Backend application development |
| Spring Boot | Main application framework |
| Spring MVC | Web controllers and HTTP request handling |
| Spring Security | Authentication and authorisation |
| Spring Data JPA | Repository and database access |
| Hibernate | Object-relational mapping |
| Jakarta Persistence | Entity mapping and persistence annotations |
| PostgreSQL | Relational database management |
| Thymeleaf | Server-side dynamic HTML templates |
| HTML5 | Website structure |
| CSS3 | Website styling |
| JavaScript | Interactive frontend functionality |
| Bootstrap 5 | Responsive user interface |
| Maven | Dependency and build management |
| Git | Source code version control |
| GitHub | Remote repository and commit history |
| IntelliJ IDEA | Integrated development environment |
| pgAdmin 4 | PostgreSQL database administration |
| HTTP Client | HTTP request development and testing |

---

## 🏗️ System Architecture

The application follows a layered architecture based on the Spring MVC development model.

```mermaid
flowchart TD
    A[Customer / Venue Owner / Administrator]
    B[HTML / CSS / Bootstrap / Thymeleaf]
    C[Spring Security]
    D[Spring MVC Controllers]
    E[Service Layer]
    F[Spring Data JPA Repositories]
    G[Java Entities / Hibernate]
    H[(PostgreSQL Database)]

    A --> B
    B --> C
    C --> D
    D --> E
    E --> F
    F --> G
    G --> H
```

### Presentation Layer

Responsible for the user interface using Thymeleaf, HTML, CSS, JavaScript and Bootstrap.

### Controller Layer

Handles incoming HTTP requests, processes user interactions and connects the presentation layer with backend functionality.

### Service Layer

Contains business logic and application workflows, including reservations, rentals, payments and audit logging.

### Repository Layer

Uses Spring Data JPA to communicate with the relational database and perform data access operations.

### Model Layer

Contains Java entities representing application data and relational database structures.

### Database Layer

Uses PostgreSQL to store and manage persistent application data.

### Security Layer

Uses Spring Security to manage authentication, authorisation and access to protected resources.

---

## 🗄️ Database Design

The application uses a PostgreSQL relational database to store interconnected business information.

### Main Entity Groups

| Entity Group | Associated Data |
|---|---|
| Customer Management | Customers and customer profiles |
| Venue Management | Venue owners, venues, rooms and room types |
| Cinema Management | Movies, event sessions and seats |
| Reservation Management | Bookings and seat reservations |
| Studio Management | Studios and room rentals |
| Equipment Management | Equipment, equipment categories and equipment rentals |
| Membership Management | Membership plans and subscriptions |
| Financial Management | Invoices, payments and payment methods |
| Administration | Audit logs and administrative records |

### Database Relationships

The following diagram illustrates the main conceptual relationships within the application.

```mermaid
erDiagram
    VENUE_OWNER ||--o{ VENUE : manages
    VENUE ||--o{ ROOM : contains
    ROOM_TYPE ||--o{ ROOM : categorises
    ROOM ||--o{ SEAT : contains
    ROOM ||--o{ EVENT_SESSION : hosts
    MOVIE ||--o{ EVENT_SESSION : scheduled_for
    CUSTOMER ||--o{ BOOKING : makes
    EVENT_SESSION ||--o{ BOOKING : receives
    BOOKING ||--o{ SEAT_RESERVATION : contains
    SEAT ||--o{ SEAT_RESERVATION : allocated_to
    CUSTOMER ||--o{ ROOM_RENTAL : requests
    CUSTOMER ||--o{ EQUIPMENT_RENTAL : requests
    EQUIPMENT_CATEGORY ||--o{ EQUIPMENT : categorises
    EQUIPMENT ||--o{ EQUIPMENT_RENTAL : rented_through
    CUSTOMER ||--o{ SUBSCRIPTION : holds
    MEMBERSHIP_PLAN ||--o{ SUBSCRIPTION : defines
    INVOICE ||--o{ PAYMENT : associated_with
    PAYMENT_METHOD ||--o{ PAYMENT : used_for
```

The database design uses:

- Primary keys.
- Foreign keys.
- Entity relationships.
- Relational data integrity.
- Object-relational mapping.
- Repository-based database operations.
- Persistent application records.

The diagram represents the conceptual design rather than an exhaustive export of the physical database schema.

---

## 🔄 CRUD Operations

CRUD represents the four fundamental database operations demonstrated within the application.

| Operation | Description | Application Example |
|---|---|---|
| Create | Add new records | Register customers or create reservations |
| Read | Retrieve existing records | Browse movies, customers and bookings |
| Update | Modify existing records | Update customer or movie information |
| Delete | Remove records where permitted | Remove eligible administrative records |

Spring Data JPA repositories provide database access, while controllers and services coordinate the corresponding application workflows.

Deletion and modification operations are subject to applicable business rules and database relationships.

---

## 🌐 REST API and HTTP Requests

The project uses Spring MVC to handle HTTP requests and application interactions.

Relevant web development concepts include:

- HTTP GET requests.
- HTTP POST requests.
- Request mappings.
- Path variables.
- Request parameters.
- Form submission.
- Controller-based request processing.
- HTTP responses.
- Database integration through repositories.

The repository also includes:

```text
requests.http
```

This file supports HTTP request development and testing through the IntelliJ IDEA HTTP Client.

The exact available endpoints and supported HTTP methods are defined in the application's controller classes.

---

## 🔐 Security and Authentication

The application integrates Spring Security to protect customer and administrative functionality.

Security features include:

- Customer registration and login.
- Password hashing using BCrypt.
- Role-based access control.
- Protected administrative pages.
- Venue management access restrictions.
- Reservation ownership checks.
- Environment-based database credentials.
- Server-side input validation.
- Database transaction management.
- Git exclusion rules for sensitive local configuration files.

Database passwords, private credentials and sensitive configuration values should not be committed to GitHub.

---

## ✅ Validation and Business Logic

The application incorporates business rules and validation mechanisms to support reliable booking and rental workflows.

Examples include:

- Customer registration validation.
- Required input validation.
- Cinema seat availability checks.
- Booking expiration management.
- Studio availability checks.
- Studio capacity validation.
- Equipment quantity validation.
- Equipment availability checks.
- Rental date and time validation.
- Membership activation and expiration management.
- Reservation ownership verification.
- Payment status management.
- Access restrictions for protected functionality.

These mechanisms support application consistency and help prevent invalid operations.

---

## 📂 Project Structure

```text
film-centre-booking-system/
│
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── ie/dbs/filmstudiobooking/
│   │   │       ├── config/
│   │   │       ├── controller/
│   │   │       ├── model/
│   │   │       ├── repository/
│   │   │       ├── service/
│   │   │       ├── AdminBookingController.java
│   │   │       ├── AdminController.java
│   │   │       ├── AdminCustomerController.java
│   │   │       ├── AdminMovieController.java
│   │   │       ├── AdminOperationsController.java
│   │   │       ├── AdminReportsController.java
│   │   │       ├── AdminScreeningController.java
│   │   │       └── FilmstudiobookingApplication.java
│   │   │
│   │   └── resources/
│   │       ├── static/
│   │       │   ├── css/
│   │       │   └── images/
│   │       ├── templates/
│   │       │   └── admin/
│   │       │       ├── audit-logs.html
│   │       │       ├── bookings.html
│   │       │       ├── customers.html
│   │       │       ├── dashboard.html
│   │       │       ├── operations.html
│   │       │       ├── reports.html
│   │       │       └── screenings.html
│   │       └── application.properties
│   │
│   └── test/
│
├── .mvn/
├── .gitignore
├── pom.xml
├── mvnw
├── mvnw.cmd
├── requests.http
└── README.md
```

The structure above highlights the principal application packages and selected administrative files. Additional controllers, entities, services, repositories and templates are available in the source code.

---

## ⚙️ Installation and Setup

### Prerequisites

Before running the application, ensure the following software is installed:

- Java Development Kit 21
- PostgreSQL
- Git
- IntelliJ IDEA or another Java-compatible IDE
- pgAdmin 4 (recommended)

The project includes the Maven Wrapper, allowing Maven commands to be executed without requiring a separate Maven installation.

### Step 1: Clone the Repository

```bash
git clone https://github.com/benosamuel2005/film-centre-booking-system.git
```

Navigate to the project directory:

```bash
cd film-centre-booking-system
```

### Step 2: Open the Project

1. Open IntelliJ IDEA.
2. Select Open Project.
3. Select the cloned project folder.
4. Allow Maven to download the required dependencies.
5. Ensure Java 21 is selected as the project SDK.

### Step 3: Configure PostgreSQL

Open pgAdmin 4 and connect to your PostgreSQL server.

Create a database named:

```text
filmstudiobooking
```

Alternatively, use:

```sql
CREATE DATABASE filmstudiobooking;
```

### Step 4: Configure Database Connectivity

Open:

```text
src/main/resources/application.properties
```

Ensure the database URL, port and username match your local PostgreSQL configuration.

Example configuration:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/filmstudiobooking
spring.datasource.username=postgres
spring.datasource.password=${DB_PASSWORD}
```

The port shown above is an example. Use the actual port configured for your PostgreSQL server.

### Step 5: Configure the Database Password

Set the required environment variable:

```text
DB_PASSWORD
```

In IntelliJ IDEA:

1. Open Run.
2. Select Edit Configurations.
3. Select the Spring Boot application configuration.
4. Locate Environment Variables.
5. Add DB_PASSWORD with your local PostgreSQL password.
6. Apply and save the configuration.

Never publish actual database credentials in the repository.

### Step 6: Run the Application

Run the following main application class:

```text
FilmstudiobookingApplication.java
```

Alternatively, on macOS or Linux:

```bash
./mvnw spring-boot:run
```

On Windows:

```bash
mvnw.cmd spring-boot:run
```

Ensure the required environment variables are available before starting the application.

### Step 7: Access the Website

Open your browser and navigate to:

```text
http://localhost:8080
```

If the application uses a different server port, use the port configured in application.properties.

Some application functionality requires appropriate reference data, sample data and authorised user accounts to be available in PostgreSQL.

---

## 🖥️ Application Demonstration

The application can be demonstrated through the following workflows.

### Customer Demonstration

1. Open the website homepage.
2. Register or log in as a customer.
3. Browse cinema venues and movies.
4. Select a screening.
5. Select available seats.
6. Complete a simulated payment.
7. Review booking confirmation and invoice information.
8. Explore studio rental functionality.
9. Explore equipment rental functionality.
10. Review membership and customer dashboard functionality.

### Venue Owner Demonstration

1. Authenticate using an authorised venue owner account.
2. Access venue-related management functionality.
3. Review venue resources.
4. Demonstrate available reservation and rental management operations.

### Administrator Demonstration

1. Authenticate using an authorised administrator account.
2. Open the administrative dashboard.
3. Demonstrate movie management.
4. Demonstrate screening management.
5. Review customer records.
6. Review booking information.
7. Explore operational management.
8. Demonstrate the reporting section.
9. Review audit log information.

### Technical Demonstration

1. Explain the Spring Boot application entry point.
2. Demonstrate controller classes.
3. Explain service-layer business logic.
4. Demonstrate Spring Data JPA repositories.
5. Explain entity relationships.
6. Review PostgreSQL tables using pgAdmin 4.
7. Demonstrate authentication and access control.
8. Explain validation and CRUD operations.
9. Review HTTP requests using requests.http.
10. Demonstrate GitHub repository and commit history.

---

## 🧪 Testing and Quality Assurance

The following areas form the application's testing and verification scope.

| Testing Area | Verification Objective |
|---|---|
| Authentication | Verify valid and invalid login behaviour |
| Registration | Verify customer registration and input validation |
| Authorisation | Verify access restrictions for protected pages |
| Cinema Booking | Verify screening and seat reservation workflows |
| Studio Rental | Verify rental dates, times and availability |
| Equipment Rental | Verify equipment quantities and availability |
| Membership | Verify subscription-related workflows |
| Payments | Verify simulated payment processing |
| CRUD Operations | Verify supported database operations |
| Database Integration | Verify persistence and retrieval of records |
| Admin Dashboard | Verify administrative navigation and functionality |
| Movie Management | Verify movie-related administrative operations |
| Reporting | Verify administrative reporting functionality |
| Audit Logs | Verify audit record retrieval and display |
| HTTP Requests | Verify applicable request and response behaviour |
| User Interface | Review responsive layouts and navigation |

The project uses browser-based interaction, IntelliJ IDEA, HTTP requests and pgAdmin 4 to support development and verification.

The table describes testing objectives and does not represent a certified record that every test has passed.

---

## 🔧 Git and Version Control

Git and GitHub are used to maintain the application's source code and development history.

Version control supports:

- Incremental application development.
- Tracking source code modifications.
- Maintaining commit history.
- Managing application updates.
- Remote repository synchronisation.
- Reviewing previous versions of the application.

### Repository Information

| Information | Details |
|---|---|
| GitHub Username | benosamuel2005 |
| Repository | film-centre-booking-system |
| Main Branch | main |
| Version Control | Git and GitHub |

Repository URL:

https://github.com/benosamuel2005/film-centre-booking-system

The commit history documents the development and refinement of the application throughout the assessment.

---

## 📈 Project Outcomes

Through the development of this project, I gained practical experience in:

- Full-stack web application development.
- Java object-oriented programming.
- Spring Boot application development.
- Spring MVC architecture.
- Relational database design.
- PostgreSQL database administration.
- Entity relationship mapping.
- Spring Data JPA repository development.
- Backend business logic implementation.
- Responsive frontend development.
- UI/UX design principles.
- Authentication and authorisation.
- Password security.
- CRUD operations.
- HTTP request handling.
- Reservation and rental workflows.
- Membership management.
- Simulated payment integration.
- Administrative dashboard development.
- Reporting and audit logging.
- Application debugging.
- Software testing.
- Git and GitHub version control.
- Software architecture and system integration.

---

## ⚠️ Project Limitations

This application is developed for academic learning and practical demonstration.

Current limitations include:

- Payment processing is simulated.
- The application requires a configured PostgreSQL database.
- Some features depend on appropriate sample and reference data.
- The application is primarily designed for local execution.
- Production deployment requires additional configuration.
- Further automated testing and security assessment are required before commercial use.

---

## 🔮 Future Enhancements

Potential future improvements include:

- Cloud deployment and public website hosting.
- Real payment gateway integration.
- Automated email notifications.
- Digital QR-code cinema tickets.
- Enhanced reporting and analytics.
- Advanced administrative dashboards.
- Improved venue owner analytics.
- Additional automated unit and integration testing.
- Mobile application integration.
- Further accessibility improvements.
- Additional security and performance optimisation.
- Automated deployment pipelines.
- Production monitoring and logging.
- Database backup and recovery mechanisms.

---

## 📊 Project Status

**Academic Assessment Submission — December 2026**

The repository contains the application implementation prepared for the Advanced Web Development CA1 individual practical assessment.

The project demonstrates the integration of frontend development, Java Spring Boot, relational databases, authentication, business logic and administrative functionality within a centralised film centre management platform.

Further testing, deployment and feature refinement may be undertaken as part of future development.

---

## 🎓 Academic Information

| Information | Details |
|---|---|
| Institution | Dublin Business School, Ireland |
| Programme | BSc (Honours) in Computing |
| Module | Advanced Web Development |
| Assessment | CA1 – Individual Practical Assessment |
| Assessment Weighting | 100% |
| Project Title | Film Centre Booking and Management System |
| Project Type | Full-Stack Web Application |
| Student Name | Beno Samuel |
| Student ID | 20060868 |
| Submission Date | 11 December 2026 |
| Academic Year | 2026–2027 |

---

## 👨‍💻 Author

### Beno Samuel

BSc (Honours) in Computing

Dublin Business School, Ireland

- GitHub: [benosamuel2005](https://github.com/benosamuel2005)
- Project Repository: [Film Centre Booking and Management System](https://github.com/benosamuel2005/film-centre-booking-system)

---

## 📚 Academic Purpose

This project was developed for academic learning, practical software development, assessment demonstration and professional portfolio development.

The application is intended to demonstrate the practical implementation of concepts covered during the Advanced Web Development module.

---

**Developed by Beno Samuel | Dublin Business School | December 2026**
