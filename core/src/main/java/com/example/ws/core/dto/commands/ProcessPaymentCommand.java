package com.example.ws.core.dto.commands;

import java.math.BigDecimal;
import java.util.UUID;

public class ProcessPaymentCommand {

	private UUID productId;
	private int productQuantity;
	private UUID orderId;
	private BigDecimal productprice;

	public ProcessPaymentCommand(UUID productId, int productQuantity, UUID orderId, BigDecimal productprice) {
		this.productId = productId;
		this.productQuantity = productQuantity;
		this.orderId = orderId;
		this.productprice = productprice;
	}

	public ProcessPaymentCommand() {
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

	public BigDecimal getProductprice() {
		return productprice;
	}

	public void setProductprice(BigDecimal productprice) {
		this.productprice = productprice;
	}

}
