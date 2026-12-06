# Loan rules

- A loan is issued for **14 days**.
- A member may have a maximum of **5 active loans** at the same time.
- A member cannot have more than one active loan for the same book.
- A book must have at least one available copy to be borrowed.
- Inactive members cannot borrow books.
- Loans become overdue when the due date has passed.
- Returning a loan increases the book’s available copies, up to its total copies.
  
- **Enforcement:** Verified against LoanService rules (5-loan cap, 14-day due window, student self-only borrowing, admin-only returns, and automatic overdue marking). 
  
- **Enforcement:** Verified against LoanService rules (5-loan cap, 14-day due window, student self-only borrowing, admin-only returns, and automatic overdue marking). 
  
- **Return and Due Rules:** Loans carry a 14-day due window, disallow duplicate returns, restrict returns to admins, and refresh overdue states before listing loans. 
