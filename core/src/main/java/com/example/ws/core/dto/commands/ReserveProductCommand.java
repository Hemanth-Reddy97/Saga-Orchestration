package com.example.ws.core.dto.commands;

import java.util.UUID;

public class ReserveProductCommand {
	private UUID productId;
	private int productQuantity;
	private UUID orderId;

	public ReserveProductCommand(UUID productId, int productQuantity, UUID orderId) {
		this.productId = productId;
		this.productQuantity = productQuantity;
		this.orderId = orderId;
	}

	public ReserveProductCommand() {
	}

	public UUID getProductId() {
		return productId;
	}

	public void setProductId(UUID productId) {
		this.productId = productId;
	}

	public int getProductQuantity() {
		return productQuantity;
	}

	public void setProductQuantity(int productQuantity) {
		this.productQuantity = productQuantity;
	}

	public UUID getOrderId() {
		return orderId;
	}

	public void setOrderId(UUID orderId) {
		this.orderId = orderId;
	}

}
