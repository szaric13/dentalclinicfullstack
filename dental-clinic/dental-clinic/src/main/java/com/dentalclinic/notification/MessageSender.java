package com.dentalclinic.notification;

import com.dentalclinic.notification.Notification.Channel;

/** A delivery provider. Throws if the message was not accepted. */
interface MessageSender {

    Channel channel();

    void send(String recipient, String subject, String body);
}
