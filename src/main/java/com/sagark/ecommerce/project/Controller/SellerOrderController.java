
package com.sagark.ecommerce.project.Controller;

import com.sagark.ecommerce.project.config.AppConstants;
import com.sagark.ecommerce.project.model.OrderStatus;
import com.sagark.ecommerce.project.paylod.SellerOrderItemDTO;
import com.sagark.ecommerce.project.paylod.SellerOrderResponse;
import com.sagark.ecommerce.project.paylod.SellerOrderStatusUpdateDTO;
import com.sagark.ecommerce.project.service.SellerOrderService;
import com.sagark.ecommerce.project.util.AuthUtil;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class SellerOrderController {

    private final SellerOrderService sellerOrderService;
    private final AuthUtil authUtil;

    public SellerOrderController(
            SellerOrderService sellerOrderService,
            AuthUtil authUtil
    ) {
        this.sellerOrderService = sellerOrderService;
        this.authUtil = authUtil;
    }

    // Get paginated orders belonging to the logged-in seller
    @GetMapping("/seller/orders")
    public ResponseEntity<SellerOrderResponse> getSellerOrders(

            @RequestParam(
                    defaultValue = AppConstants.PAGE_NUMBER
            ) Integer pageNumber,

            @RequestParam(
                    defaultValue = AppConstants.PAGE_SIZE
            ) Integer pageSize,

            @RequestParam(
                    defaultValue = "orderItemId"
            ) String sortBy,

            @RequestParam(
                    defaultValue = AppConstants.SORT_DIR
            ) String sortOrder
    ) {

        String email = authUtil.loggedInEmail();

        SellerOrderResponse orders = sellerOrderService.getSellerOrders(
                email,
                pageNumber,
                pageSize,
                sortBy,
                sortOrder
        );

        return new ResponseEntity<>(orders, HttpStatus.OK);
    }

    // Get only this seller's items from a particular order
    @GetMapping("/seller/orders/{orderId}")
    public ResponseEntity<List<SellerOrderItemDTO>> getSellerOrderById(
            @PathVariable Long orderId
    ) {

        String email = authUtil.loggedInEmail();

        List<SellerOrderItemDTO> orderItems =
                sellerOrderService.getSellerOrderById(email, orderId);

        return new ResponseEntity<>(orderItems, HttpStatus.OK);
    }

    // Update fulfillment status of one seller-owned order item
    @PatchMapping("/seller/orders/items/{orderItemId}/status")
    public ResponseEntity<SellerOrderItemDTO> updateOrderItemStatus(

            @PathVariable Long orderItemId,

            @Valid @RequestBody SellerOrderStatusUpdateDTO request
    ) {

        String email = authUtil.loggedInEmail();

        SellerOrderItemDTO updatedItem =
                sellerOrderService.updateOrderItemStatus(
                        email,
                        orderItemId,
                        request.getStatus()
                );

        return new ResponseEntity<>(updatedItem, HttpStatus.OK);
    }
}
