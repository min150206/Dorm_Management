package com.dorm.model;

import com.dorm.model.enums.Role;

public class Account extends BaseEntity<Integer> {

    private String  username;
    private String  password;
    private Role    role;
    private boolean active = true;

    public Account() {
    }

    public Account(Integer accountId, String username, String password, Role role, boolean active) {
        super(accountId);
        this.username = username;
        this.password = password;
        this.role     = role;
        this.active   = active;
    }

    public Account(Integer accountId, String username, String password, Role role) {
        this(accountId, username, password, role, true);
    }

    public Integer getAccountId()               { return getId(); }
    public void    setAccountId(Integer id)      { setId(id); }

    public String  getUsername()                 { return username; }
    public void    setUsername(String username)  { this.username = username; }

    public String  getPassword()                 { return password; }
    public void    setPassword(String password)  { this.password = password; }

    public Role    getRole()                     { return role; }
    public void    setRole(Role role)            { this.role = role; }

    public boolean isActive()                    { return active; }
    public void    setActive(boolean active)     { this.active = active; }

    @Override
    public String toString() {
        return "Account{" +
                "accountId=" + getId() +
                ", username='" + username + '\'' +
                ", role=" + role +
                ", active=" + active +
                '}';
    }
}
