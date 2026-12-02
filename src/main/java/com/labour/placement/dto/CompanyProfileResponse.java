package com.labour.placement.dto;
import com.labour.placement.model.ClientOrganization;
public record CompanyProfileResponse(Long id, String orgName, String contactPerson,
    String email, String phone, String address) {
    public static CompanyProfileResponse from(ClientOrganization c) {
        return new CompanyProfileResponse(c.getId(), c.getOrgName(), c.getContactPerson(),
            c.getEmail(), c.getPhone(), c.getAddress());
    }
}
