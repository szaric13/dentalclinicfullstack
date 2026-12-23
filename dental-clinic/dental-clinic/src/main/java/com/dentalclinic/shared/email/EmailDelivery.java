package com.dentalclinic.shared.email;

/** Whether emails reach anybody. Without a provider the application runs, but must not promise a message. */
public interface EmailDelivery {

    boolean isAvailable();
}
