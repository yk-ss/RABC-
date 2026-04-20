package com.example.keti.admin.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MenuAdminItem {
    private Long id;
    private Long systemId;
    private String systemCode;
    private String systemName;
    private Long parentId;
    private String path;
    private String name;
    private String component;
    private Integer sortNo;
    private Integer visible;
}
