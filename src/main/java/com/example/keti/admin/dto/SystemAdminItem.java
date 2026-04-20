package com.example.keti.admin.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SystemAdminItem {
    private Long id;
    private String systemCode;
    private String systemName;
    private Integer status;
}
