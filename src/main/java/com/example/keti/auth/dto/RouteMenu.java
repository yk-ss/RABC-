package com.example.keti.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class RouteMenu {
    private String path;
    private String name;
    private String component;
    private String permission;
}
