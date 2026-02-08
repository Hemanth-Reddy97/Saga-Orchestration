package com.example.ws.core.dto.commands;

import java.util.UUID;

public class ApproveOrderCommand {

	private UUID orderid;

	public UUID getOrderid() {
		return orderid;
	}

	public void setOrderid(UUID orderid) {
		this.orderid = orderid;
	}

	public ApproveOrderCommand(UUID orderid) {
		super();
		this.orderid = orderid;
	}

	public ApproveOrderCommand() {
		super();
	}

}
