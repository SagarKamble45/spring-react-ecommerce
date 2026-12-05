
package com.sagark.ecommerce.project.service;

import com.sagark.ecommerce.project.exceptions.APIException;
import com.sagark.ecommerce.project.exceptions.ResourceNotFoundException;
import com.sagark.ecommerce.project.model.Cart;
import com.sagark.ecommerce.project.model.CartItem;
import com.sagark.ecommerce.project.model.Product;
import com.sagark.ecommerce.project.paylod.CartDTO;
import com.sagark.ecommerce.project.paylod.CartItemDTO;
import com.sagark.ecommerce.project.paylod.ProductDTO;
import com.sagark.ecommerce.project.repositories.CartItemRepository;
import com.sagark.ecommerce.project.repositories.CartRepository;
import com.sagark.ecommerce.project.repositories.ProductRepository;
import com.sagark.ecommerce.project.util.AuthUtil;
import com.sagark.ecommerce.project.util.ImageNameUtil;
import jakarta.transaction.Transactional;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class CartServiceImpl implements CartService {

    @Autowired
    CartRepository cartRepository;

    @Autowired
    ProductRepository productRepository;

    @Autowired
    CartItemRepository cartItemRepository;

    @Autowired
    private AuthUtil authUtil;

    @Autowired
    private ImageNameUtil imageNameUtil;

    @Autowired
    ModelMapper modelMapper;

    @Autowired
    OrderPricingService orderPricingService;


    // Calculate delivery charge and final payable amount using backend pricing rules.
    // Cart totalPrice always represents only the product subtotal.
    private void setCartPricing(CartDTO cartDTO) {

        Double subtotal = cartDTO.getTotalPrice() == null
                ? 0.0
                : cartDTO.getTotalPrice();

        cartDTO.setDeliveryCharge(
                orderPricingService.calculateDeliveryCharge(subtotal)
        );

        cartDTO.setFinalAmount(
                orderPricingService.calculateFinalAmount(subtotal)
        );
    }


    // Add a product to the user's cart.
    @Transactional
    @Override
    public CartDTO addProductToCart(Long productId, Integer quantity) {

        // Validate the requested quantity.
        if (quantity == null || quantity <= 0) {
            throw new APIException(
                    "Product quantity must be greater than zero"
            );
        }

        // Find the existing cart or create a new cart.
        Cart cart = createCart();

        // Find the requested product.
        Product product = productRepository.findById(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product",
                                "productId",
                                productId
                        )
                );

        // Prevent adding the same product more than once.
        CartItem cartItem =
                cartItemRepository.findCartItemByProductIdAndCartId(
                        cart.getCartId(),
                        productId
                );

        if (cartItem != null) {
            throw new APIException(
                    "Product " + product.getProductName()
                            + " already exists in the cart"
            );
        }

        // Check available inventory without deducting product stock.
        if (product.getQuantity() == null
                || product.getQuantity() < quantity) {

            throw new APIException(
                    "Insufficient stock for " + product.getProductName()
            );
        }

        // Create a new cart item.
        CartItem newCartItem = new CartItem();

        newCartItem.setProduct(product);
        newCartItem.setCart(cart);
        newCartItem.setQuantity(quantity);
        newCartItem.setDiscount(product.getDiscount());
        newCartItem.setProductPrice(product.getSpecialPrice());

        cartItemRepository.save(newCartItem);

        // Update the cart subtotal.
        cart.setTotalPrice(
                cart.getTotalPrice()
                        + (product.getSpecialPrice() * quantity)
        );

        cartRepository.save(cart);

        // Return the updated cart with delivery pricing.
        return getCart(
                authUtil.loggedInEmail(),
                cart.getCartId()
        );
    }


    // Find the user's existing cart or create a new one.
    private Cart createCart() {

        Cart userCart = cartRepository.findCartByEmail(
                authUtil.loggedInEmail()
        );

        if (userCart != null) {
            return userCart;
        }

        // Create a new cart with an initial subtotal of zero.
        Cart cart = new Cart();

        cart.setTotalPrice(0.00);
        cart.setUser(authUtil.loggedInUser());

        return cartRepository.save(cart);
    }


    // Retrieve all carts with their products and pricing details.
    @Override
    public List<CartDTO> getAllCarts() {

        List<Cart> carts = cartRepository.findAll();

        if (carts.isEmpty()) {
            throw new APIException("No cart exists");
        }

        return carts.stream()
                .map(cart -> {

                    // Convert the cart entity into CartDTO.
                    CartDTO cartDTO = modelMapper.map(
                            cart,
                            CartDTO.class
                    );

                    // Convert cart items into product DTOs.
                    List<ProductDTO> products = cart.getCartItems()
                            .stream()
                            .map(cartItem -> {

                                ProductDTO productDTO = modelMapper.map(
                                        cartItem.getProduct(),
                                        ProductDTO.class
                                );

                                // Display the quantity stored in the cart.
                                productDTO.setQuantity(
                                        cartItem.getQuantity()
                                );

                                return productDTO;
                            })
                            .toList();

                    cartDTO.setProducts(products);

                    // Populate delivery charge and final payable amount.
                    setCartPricing(cartDTO);

                    return cartDTO;
                })
                .toList();
    }


    // Retrieve a specific user's cart.
    @Override
    public CartDTO getCart(String emailId, Long cartId) {

        Cart cart = cartRepository.findCartByEmailAndCartId(
                emailId,
                cartId
        );

        if (cart == null) {
            throw new ResourceNotFoundException(
                    "Cart",
                    "cartId",
                    cartId
            );
        }

        // Convert the cart entity into CartDTO.
        CartDTO cartDTO = modelMapper.map(
                cart,
                CartDTO.class
        );

        // Convert cart items into product DTOs.
        List<ProductDTO> products = cart.getCartItems()
                .stream()
                .map(cartItem -> {

                    ProductDTO productDTO = modelMapper.map(
                            cartItem.getProduct(),
                            ProductDTO.class
                    );

                    // Display cart quantity without modifying inventory.
                    productDTO.setQuantity(
                            cartItem.getQuantity()
                    );

                    // Construct the complete product image URL.
                    productDTO.setImage(
                            imageNameUtil.constructImageUrl(
                                    productDTO.getImage()
                            )
                    );

                    return productDTO;
                })
                .toList();

        cartDTO.setProducts(products);

        // Populate delivery charge and final payable amount.
        setCartPricing(cartDTO);

        return cartDTO;
    }


    // Update the quantity of an existing product in the cart.
    @Transactional
    @Override
    public CartDTO updateProductQuantityInCart(
            Long productId,
            Integer quantity
    ) {

        String emailId = authUtil.loggedInEmail();

        // Find the user's cart.
        Cart userCart = cartRepository.findCartByEmail(emailId);

        if (userCart == null) {
            throw new APIException("Cart not found.");
        }

        Long cartId = userCart.getCartId();

        // Find the product.
        Product product = productRepository.findById(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product",
                                "productId",
                                productId
                        )
                );

        // Find the product inside the cart.
        CartItem cartItem =
                cartItemRepository.findCartItemByProductIdAndCartId(
                        cartId,
                        productId
                );

        if (cartItem == null) {
            throw new APIException(
                    "Product is not available in the cart."
            );
        }

        // Calculate the resulting quantity.
        int newQuantity = cartItem.getQuantity() + quantity;

        if (newQuantity < 0) {
            throw new APIException(
                    "Product quantity cannot be negative."
            );
        }

        // Remove the product when its quantity reaches zero.
        if (newQuantity == 0) {

            deleteProductFromCart(cartId, productId);

            return getCart(emailId, cartId);
        }

        // Validate stock against the requested cart quantity.
        if (product.getQuantity() == null
                || newQuantity > product.getQuantity()) {

            throw new APIException(
                    "Insufficient stock for " + product.getProductName()
            );
        }

        // Update the cart item's quantity and current product pricing.
        cartItem.setQuantity(newQuantity);
        cartItem.setProductPrice(product.getSpecialPrice());
        cartItem.setDiscount(product.getDiscount());

        // Update the cart subtotal using the quantity difference.
        userCart.setTotalPrice(
                userCart.getTotalPrice()
                        + (quantity * product.getSpecialPrice())
        );

        cartItemRepository.save(cartItem);
        cartRepository.save(userCart);

        // Return the updated cart with recalculated delivery pricing.
        return getCart(emailId, cartId);
    }


    // Remove a product from the cart.
    @Override
    public String deleteProductFromCart(
            Long cartId,
            Long productId
    ) {

        // Find the requested cart.
        Cart cart = cartRepository.findById(cartId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Cart",
                                "cartId",
                                cartId
                        )
                );

        // Find the product inside the cart.
        CartItem cartItem =
                cartItemRepository.findCartItemByProductIdAndCartId(
                        cartId,
                        productId
                );

        if (cartItem == null) {
            throw new ResourceNotFoundException(
                    "Product",
                    "productId",
                    productId
            );
        }

        // Subtract the removed product amount from the cart subtotal.
        cart.setTotalPrice(
                Math.max(
                        0,
                        cart.getTotalPrice()
                                - (cartItem.getProductPrice()
                                * cartItem.getQuantity())
                )
        );

        // Delete the cart item.
        cartItemRepository.deleteCartItemByProductIdAndCartId(
                cartId,
                productId
        );

        cartRepository.save(cart);

        return "Product "
                + cartItem.getProduct().getProductName()
                + " removed from the cart !!!";
    }


    // Update product pricing in all relevant cart information.
    @Override
    public void updateProductInCarts(Long cartId, Long productId) {

        // Find the cart.
        Cart cart = cartRepository.findById(cartId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Cart",
                                "cartId",
                                cartId
                        )
                );

        // Find the updated product.
        Product product = productRepository.findById(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product",
                                "productId",
                                productId
                        )
                );

        // Find the product inside the cart.
        CartItem cartItem =
                cartItemRepository.findCartItemByProductIdAndCartId(
                        cartId,
                        productId
                );

        if (cartItem == null) {
            throw new APIException(
                    "Product " + product.getProductName()
                            + " not available"
            );
        }

        // Remove the old product amount from the cart subtotal.
        double cartPrice = cart.getTotalPrice()
                - (cartItem.getProductPrice()
                * cartItem.getQuantity());

        // Update the cart item with the latest product price and discount.
        cartItem.setProductPrice(product.getSpecialPrice());
        cartItem.setDiscount(product.getDiscount());

        // Add the updated product amount to the cart subtotal.
        cart.setTotalPrice(
                cartPrice
                        + (cartItem.getProductPrice()
                        * cartItem.getQuantity())
        );

        cartItemRepository.save(cartItem);
        cartRepository.save(cart);
    }


    // Create a new cart or replace the existing cart items.
    @Transactional
    @Override
    public String createOrUpdateCartWithItems(
            List<CartItemDTO> cartItems
    ) {

        String emailId = authUtil.loggedInEmail();

        Cart existingCart = cartRepository.findCartByEmail(emailId);

        // Validate the request before modifying the existing cart.
        if (cartItems == null) {
            throw new APIException("Cart items cannot be null");
        }

        // Validate product IDs, quantities, duplicates, and stock.
        List<Product> products = new ArrayList<>();
        Set<Long> productIds = new HashSet<>();

        for (CartItemDTO cartItemDTO : cartItems) {

            if (cartItemDTO.getProductId() == null) {
                throw new APIException(
                        "Product ID cannot be null"
                );
            }

            if (cartItemDTO.getQuantity() == null
                    || cartItemDTO.getQuantity() <= 0) {

                throw new APIException(
                        "Product quantity must be greater than zero."
                );
            }

            Long productId = cartItemDTO.getProductId();

            // Prevent duplicate products in the request.
            if (!productIds.add(productId)) {
                throw new APIException(
                        "Duplicate products are not allowed in the cart."
                );
            }

            // Find the requested product.
            Product product = productRepository.findById(productId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Product",
                                    "productId",
                                    productId
                            )
                    );

            // Validate available inventory.
            if (product.getQuantity() == null
                    || product.getQuantity() < cartItemDTO.getQuantity()) {

                throw new APIException(
                        "Insufficient stock for "
                                + product.getProductName()
                );
            }

            products.add(product);
        }

        // Create a new cart if the user does not have one.
        if (existingCart == null) {

            existingCart = new Cart();

            existingCart.setTotalPrice(0.00);
            existingCart.setUser(authUtil.loggedInUser());

            existingCart = cartRepository.save(existingCart);

        } else {

            // Clear existing cart items only after validation succeeds.
            cartItemRepository.deleteAllByCartId(
                    existingCart.getCartId()
            );
        }

        double totalPrice = 0.00;

        // Rebuild cart items using the validated products.
        for (int i = 0; i < cartItems.size(); i++) {

            CartItemDTO cartItemDTO = cartItems.get(i);

            Product product = products.get(i);

            CartItem cartItem = new CartItem();

            cartItem.setProduct(product);
            cartItem.setCart(existingCart);
            cartItem.setQuantity(cartItemDTO.getQuantity());
            cartItem.setProductPrice(product.getSpecialPrice());
            cartItem.setDiscount(product.getDiscount());

            cartItemRepository.save(cartItem);

            // Calculate the product subtotal.
            totalPrice += product.getSpecialPrice()
                    * cartItemDTO.getQuantity();
        }

        // Save the updated subtotal.
        existingCart.setTotalPrice(totalPrice);

        cartRepository.save(existingCart);

        return "Cart created/updated with the new items successfully";
    }
}
