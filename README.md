README.md  
## Release Notes (Post-PR #19)  
- Integrated frontend screens (LoginView, MemberView, SignUpView) with controllers, services, repositories, and DatabaseManager.  
- Enforced deactivated student member login checks and linked-member account selection.  
- Added docs/loan-rules.md alongside core project documentation in /docs. 
  
## Setup and Troubleshooting  
- SeedDataInitializer populates starter records on startup when needed; verify DatabaseManager if startup fails.  
- SessionManager tracks active session state after AuthService sign-in. 
