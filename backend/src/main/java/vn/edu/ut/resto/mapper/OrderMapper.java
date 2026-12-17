package vn.edu.ut.resto.mapper;

import org.springframework.stereotype.Component;

import vn.edu.ut.resto.dto.request.CreateOrderRequest;

import vn.edu.ut.resto.dto.response.OrderItemResponse;
import vn.edu.ut.resto.dto.response.OrderResponse;

import vn.edu.ut.resto.dto.response.ShippingDetailResponse;
import vn.edu.ut.resto.model.Order;
import vn.edu.ut.resto.model.Payment;
import vn.edu.ut.resto.model.OrderItem;
import vn.edu.ut.resto.model.ShippingDetail;

import java.util.List;

@Component
public class OrderMapper {

    public Order toEntity(
            CreateOrderRequest request
    ) {

        Order order = new Order();

        order.setOrderType(
                request.getOrderType()
        );

        order.setNote(
                request.getNote()
        );

        return order;
    }


    public OrderResponse toResponse(
            Order order
    ) {

        OrderResponse response =
                toSummaryResponse(
                        order
                );


        if (order.getOrderItems() != null) {

            List<OrderItemResponse> items =
                    order.getOrderItems()
                            .stream()
                            .map(
                                    this::toItemResponse
                            )
                            .toList();


            response.setItems(
                    items
            );

        } else {

            response.setItems(
                    List.of()
            );
        }


        return response;
    }

    public OrderResponse toAdminSummary(Order order, Payment payment) {
        OrderResponse response = toSummaryResponse(order);
        if (payment != null) {
            response.setCashierId(payment.getCashier() == null ? null : payment.getCashier().getId());
            response.setCashierName(payment.getCashierName());
            response.setPaidAmount(payment.getAmount());
            response.setPaidAt(payment.getPaidAt());
            response.setPaymentMethod(payment.getPaymentMethod());
        }
        return response;
    }

    public OrderResponse toSummaryResponse(
            Order order
    ) {

        OrderResponse response =
                new OrderResponse();


        response.setId(
                order.getId()
        );


        response.setCreatedAt(
                order.getCreatedAt()
        );


        response.setOrderType(
                order.getOrderType()
        );


        response.setStatus(
                order.getStatus()
        );


        response.setNote(
                order.getNote()
        );


        response.setTotalPrice(
                order.getTotalPrice()
        );


        if (order.getTable() != null) {

            response.setTableId(
                    order.getTable()
                            .getId()
            );


            response.setTableNumber(
                    order.getTable()
                            .getTableNumber()
            );
        }


        if (order.getUser() != null) {

            response.setStaffId(
                    order.getUser()
                            .getId()
            );


            response.setStaffName(
                    order.getUser()
                            .getFullName()
            );
        }


        if (order.getShippingDetail() != null) {

            response.setShippingDetail(
                    toShippingDetailResponse(
                            order.getShippingDetail()
                    )
            );
        }


        response.setItems(
                List.of()
        );


        return response;
    }

    private OrderItemResponse toItemResponse(
            OrderItem item
    ) {

        OrderItemResponse response =
                new OrderItemResponse();


        response.setId(
                item.getId()
        );

        response.setPrice(
                item.getPrice()
        );

        response.setQuantity(
                item.getQuantity()
        );

        response.setNote(
                item.getNote()
        );

        response.setStatus(
                item.getStatus()
        );


        response.setLineTotal(
                item.getPrice()
                        * item.getQuantity()
        );


        if (item.getProduct() != null) {

            response.setProductId(
                    item.getProduct()
                            .getId()
            );

            response.setProductName(
                    item.getProduct()
                            .getName()
            );
        }


        return response;
    }

    private ShippingDetailResponse toShippingDetailResponse(
            ShippingDetail shippingDetail
    ) {

        ShippingDetailResponse response =
                new ShippingDetailResponse();


        response.setId(
                shippingDetail.getId()
        );

        response.setCustomerName(
                shippingDetail.getCustomerName()
        );

        response.setCustomerPhone(
                shippingDetail.getCustomerPhone()
        );

        response.setAddress(
                shippingDetail.getAddress()
        );

        response.setDistance(
                shippingDetail.getDistance()
        );

        response.setEstimatedTime(
                shippingDetail.getEstimatedTime()
        );


        return response;
    }
}