package com.example.ws.core.events;

import java.math.BigDecimal;
import java.util.UUID;

public class ProductReservedEvent {
	
	private UUID orderId;
	private UUID productId;
	private BigDecimal productPrice;
	private int productQuantity;
	public ProductReservedEvent() {
		super();
	}
	public ProductReservedEvent(UUID orderId, UUID productId, BigDecimal productPrice, int productQuantity) {
		super();
		this.orderId = orderId;
		this.productId = productId;
		this.productPrice = productPrice;
		this.productQuantity = productQuantity;
	}
	public UUID getOrderId() {
		return orderId;
	}
	public void setOrderId(UUID orderId) {
		this.orderId = orderId;
	}
	public UUID getProductId() {
		return productId;
	}
	public void setProductId(UUID productId) {
		this.productId = productId;
	}
	public BigDecimal getProductPrice() {
		return productPrice;
	}
	public void setProductPrice(BigDecimal productPrice) {
		this.productPrice = productPrice;
	}
	public int getProductQuantity() {
		return productQuantity;
	}
	public void setProductQuantity(int productQuantity) {
		this.productQuantity = productQuantity;
	}
	
	

}
