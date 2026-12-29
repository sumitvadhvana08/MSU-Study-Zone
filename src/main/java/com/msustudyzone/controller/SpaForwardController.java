package com.msustudyzone.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Forwards React client-side routes to index.html so browser refreshes work
 * without interfering with /api/** endpoints or missing static assets (which return 404).
 */
@Controller
public class SpaForwardController {

    @GetMapping({
            "/",
            "/about",
            "/contact",
            "/login",
            "/register",
            "/student",
            "/student/dashboard",
            "/student/materials",
            "/student/timetable",
            "/student/profile",
            "/admin",
            "/admin/dashboard",
            "/admin/branches",
            "/admin/semesters",
            "/admin/subjects",
            "/admin/materials",
            "/admin/timetable",
            "/admin/students"
    })
    public String forwardToIndex() {
        return "forward:/index.html";
    }
}
