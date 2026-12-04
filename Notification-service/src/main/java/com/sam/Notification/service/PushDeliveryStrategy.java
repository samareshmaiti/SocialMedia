//package com.sam.Notification.service.service;
//
//import com.sam.Notification.service.domin.NotificationDelivery;
//import com.sam.Notification.service.utility.NotificationChannel;
//
//import lombok.extern.slf4j.Slf4j;
//
//import org.springframework.stereotype.Component;
//
//@Component
//@Slf4j
//public class PushDeliveryStrategy implements NotificationChannelStrategy {
//
//    @Override
//    public NotificationChannel getChannel() {
//        return NotificationChannel.PUSH;
//    }
//
//    @Override
//    public void send(NotificationDelivery delivery) {
//
//        if (delivery == null) {
//            throw new IllegalArgumentException(
//                    "Notification delivery cannot be null"
//            );
//        }
//
//        throw new UnsupportedOperationException(
//                "Firebase Cloud Messaging is not configured yet"
//        );
//    }
//}
