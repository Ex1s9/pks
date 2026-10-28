package ru.mirea.accesscontrol.model;

public class AppUser {
    private int id;
    private int roleId;
    private String firstName;
    private String lastName;
    private String middleName;

    public AppUser(int id, int roleId, String firstName, String lastName, String middleName){
        this.id = id;
        this.roleId = roleId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.middleName = middleName;
    }

    public int getId(){
        return id;
    }

    public int getRoleId(){
        return roleId;
    }

    public String getFirstName(){
        return firstName;
    }

    public void setFirstName(String firstName){
        this.firstName = firstName;
    }

    public String getLastName(){
        return lastName;
    }

    public void setLastName(String lastName){
        this.lastName = lastName;
    }

    public String getMiddleName(){
        return middleName;
    }

    public String getFullName() {
        return lastName + " " + firstName + " " + middleName;
    }

    public String getShortName() {
        return lastName + " " + initial(firstName) + initial(middleName);
    }

    private static String initial(String name) {
        return name == null || name.isBlank() ? "" : name.charAt(0) + ".";
    }

    public void setMiddleName(String middleName){
        this.middleName = middleName;
    }
}
