package com.example.ws.core.events;

import java.util.UUID;

public class ProductReservationFailedEvent {

	private UUID productId;
	private UUID orderId;
	private int productQuantity;

	public ProductReservationFailedEvent(UUID productId, UUID orderId, int productQuantity) {
		this.productId = productId;
		this.orderId = orderId;
		this.productQuantity = productQuantity;
	}

	public ProductReservationFailedEvent() {
	}

	public UUID getProductId() {
		return productId;
	}

	public void setProductId(UUID productId) {
		this.productId = productId;
	}

	public UUID getOrderId() {
		return orderId;
	}

	public void setOrderId(UUID orderId) {
		this.orderId = orderId;
	}

	public int getProductQuantity() {
		return productQuantity;
	}

	public void setProductQuantity(int productQuantity) {
		this.productQuantity = productQuantity;
	}

}
