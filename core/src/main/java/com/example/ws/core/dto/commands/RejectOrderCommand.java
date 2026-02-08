package com.example.ws.core.dto.commands;

import java.util.UUID;

public class RejectOrderCommand {
	
	private UUID orderId;

	public RejectOrderCommand(UUID orderId) {
		super();
		this.orderId = orderId;
	}

	public RejectOrderCommand() {
		super();
	}

	public UUID getOrderId() {
		return orderId;
	}

	public void setOrderId(UUID orderId) {
		this.orderId = orderId;
	}

}
