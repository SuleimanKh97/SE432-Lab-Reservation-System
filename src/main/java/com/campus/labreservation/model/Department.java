package com.campus.labreservation.model;

/**
 * Represents an academic department belonging to a faculty.
 */
public class Department {

    private int id;
    private int facultyId;
    private String name;
    private String facultyName;

    public Department() {
    }

    public Department(int id, int facultyId, String name, String facultyName) {
        this.id = id;
        this.facultyId = facultyId;
        this.name = name;
        this.facultyName = facultyName;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getFacultyId() {
        return facultyId;
    }

    public void setFacultyId(int facultyId) {
        this.facultyId = facultyId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getFacultyName() {
        return facultyName;
    }

    public void setFacultyName(String facultyName) {
        this.facultyName = facultyName;
    }
}
