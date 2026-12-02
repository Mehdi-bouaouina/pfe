package com.leoni.platform.service;

import com.leoni.platform.entity.Account;
import com.leoni.platform.repository.AccountRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AccountService {

    private final AccountRepository accountRepository;

    public AccountService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    public List<Account> getAllAccounts() {
        return accountRepository.findAll();
    }

    public Account save(Account account) {
        return accountRepository.save(account);
    }

    public void delete(Long id) {
        accountRepository.deleteById(id);
    }

    public Account getOrCreate(String accountNumber, String accountName, String region) {
        return accountRepository.findByAccountNumber(accountNumber)
                .orElseGet(() -> {
                    Account account = new Account();
                    account.setAccountNumber(accountNumber);
                    account.setAccountName(accountName);
                    account.setRegion(region);
                    return accountRepository.save(account);
                });
    }
}