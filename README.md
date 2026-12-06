# CampusLib 
  
A desktop library management system for a campus library, built with JavaFX. Administrators manage books, members, and loans. Students sign in to see their own loans and account. 
  
## Overview  
- **Type:** Desktop application built with JavaFX (FXML views and CSS stylesheets)  
- **Architecture:** Layered MVC with services, repositories, observer components, and session management  
- **Persistence and Security:** Local database storage with transaction helpers, validation checks, and role-based access 
  
## Features  
- **Authentication and Accounts:** Sign in, register via sign-up with linked-member selection, and enforce account status checks (including blocking login for deactivated student members).  
- **Members and Catalog:** Manage library members, view book availability, and track loan and return workflows.  
- **Borrowing Rules:** Enforces loan rules from docs/loan-rules.md (14-day loan period, maximum 5 active loans per member, one active loan per book per member, and active-member checks). 
  
## Documentation  
- docs/architecture.md  
- docs/user-guide.md  
- docs/loan-rules.md  
- docs/demo-script.md  
- docs/ui-style-guide.md 
  
## Getting Started and Troubleshooting  
- Run the JavaFX application and check startup initialization logs if the database or seed data needs attention.  
- Verify active session state and database connection settings when troubleshooting sign-in or data load issues. 
