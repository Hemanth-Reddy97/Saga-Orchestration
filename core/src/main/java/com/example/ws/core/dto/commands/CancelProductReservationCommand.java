package com.example.ws.core.dto.commands;

import java.util.UUID;

public class CancelProductReservationCommand {
	
	private UUID productId;
	
	private UUID orderId;
	
	private int productQuantity;

	public CancelProductReservationCommand(UUID productId, UUID orderId, int productQuantity) {
		this.productId = productId;
		this.orderId = orderId;
		this.productQuantity = productQuantity;
	}

	public CancelProductReservationCommand() {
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
