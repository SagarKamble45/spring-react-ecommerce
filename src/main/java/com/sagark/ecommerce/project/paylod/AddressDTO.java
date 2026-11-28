package com.sagark.ecommerce.project.paylod;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


//updated one
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AddressDTO {

    private Long addressId;

    private String fullName;

    private String phone;

    private String address;

    private String city;

    private String state;

    private String country;

    private String pincode;
}
