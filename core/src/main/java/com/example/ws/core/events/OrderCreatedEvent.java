package com.example.ws.core.events;

import java.io.Serializable;
import java.util.UUID;

public class OrderCreatedEvent implements Serializable {

	private static final long serialVersionUID = -282216381129071761L;

	private UUID orderId;

	private UUID customerId;

	private UUID productId;

	private int productQuantity;

	public OrderCreatedEvent() {
	}

	public OrderCreatedEvent(UUID orderId, UUID customerId, UUID productId, int productQuantity) {
		this.orderId = orderId;
		this.customerId = customerId;
		this.productId = productId;
		this.productQuantity = productQuantity;
	}

	public UUID getOrderId() {
		return orderId;
	}

	public void setOrderId(UUID orderId) {
		this.orderId = orderId;
	}

	public UUID getCustomerId() {
		return customerId;
	}

	public void setCustomerId(UUID customerId) {
		this.customerId = customerId;
	}

	public UUID getProductId() {
		return productId;
	}

	public void setProductId(UUID productId) {
		this.productId = productId;
	}

	public Integer getProductQuantity() {
		return productQuantity;
	}

	public void setProductQuantity(int productQuantity) {
		this.productQuantity = productQuantity;
	}


}
