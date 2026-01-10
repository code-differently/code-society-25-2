package com.codedifferently.lesson17.bank;

import com.codedifferently.lesson17.bank.exceptions.AccountNotFoundException;
import com.codedifferently.lesson17.bank.exceptions.IllegalOperationException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Represents a bank ATM with audit logging capabilities. */
public class BankAtm {

  private final Map<UUID, Customer> customerById = new HashMap<>();
  private final Map<String, CheckingAccount> accountByNumber = new HashMap<>();
  private final AuditLog auditLog = new AuditLog();

  /**
   * Gets the audit log for this ATM.
   *
   * @return The audit log instance.
   */
  public AuditLog getAuditLog() {
    return auditLog;
  }

  /**
   * Adds a checking account to the bank.
   *
   * @param account The account to add.
   */
  public void addAccount(CheckingAccount account) {
    accountByNumber.put(account.getAccountNumber(), account);
    account
        .getOwners()
        .forEach(
            owner -> {
              customerById.put(owner.getId(), owner);
            });
    
    // Log account creation
    String accountType = account instanceof SavingsAccount ? "SavingsAccount" : "CheckingAccount";
    auditLog.logTransaction(account.getAccountNumber(), "ACCOUNT_CREATED", 
        account.getBalance(), "New " + accountType + " created");
  }

  /**
   * Finds all accounts owned by a customer.
   *
   * @param customerId The ID of the customer.
   * @return The unique set of accounts owned by the customer.
   */
  public Set<CheckingAccount> findAccountsByCustomerId(UUID customerId) {
    return customerById.containsKey(customerId)
        ? customerById.get(customerId).getAccounts()
        : Set.of();
  }

  /**
   * Deposits funds into an account.
   *
   * @param accountNumber The account number.
   * @param amount The amount to deposit.
   */
  public void depositFunds(String accountNumber, double amount) {
    CheckingAccount account = getAccountOrThrow(accountNumber);
    account.deposit(amount);
    
    // Log the transaction
    auditLog.logTransaction(accountNumber, "DEPOSIT", amount, "Cash deposit");
  }

  /**
   * Deposits funds into an account using a check.
   * Note: SavingsAccount does not support check deposits.
   *
   * @param accountNumber The account number.
   * @param check The check to deposit.
   */
  public void depositFunds(String accountNumber, Check check) {
    CheckingAccount account = getAccountOrThrow(accountNumber);
    
    // Restrict check operations for SavingsAccount (SOLID: Liskov Substitution Principle)
    if (account instanceof SavingsAccount) {
      throw new IllegalOperationException("SavingsAccount does not support check operations");
    }
    
    check.depositFunds(account);
    
    // Log the transaction
    auditLog.logTransaction(accountNumber, "CHECK_DEPOSIT", check.getAmount(), 
        "Check deposit from account " + check.getAccount().getAccountNumber());
  }

  /**
   * Withdraws funds from an account.
   *
   * @param accountNumber
   * @param amount
   */
  public void withdrawFunds(String accountNumber, double amount) {
    CheckingAccount account = getAccountOrThrow(accountNumber);
    account.withdraw(amount);
  }

  /**
   * Gets an account by its number or throws an exception if not found.
   *
   * @param accountNumber The account number.
   * @return The account.
   */
  private CheckingAccount getAccountOrThrow(String accountNumber) {
    CheckingAccount account = accountByNumber.get(accountNumber);
    if (account == null || account.isClosed()) {
      throw new AccountNotFoundException("Account not found");
    }
    return account;
  }
}
