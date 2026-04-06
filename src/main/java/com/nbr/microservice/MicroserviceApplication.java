package com.nbr.microservice;

import com.nbr.lpco.LpcoApplication;
import com.nbr.oga.OgaApplication;
import com.nbr.payment.PaymentApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;

public class MicroserviceApplication {

    public static void main(String[] args) throws InterruptedException {

        // Each context loads its own uniquely-named config file so that
        // multiple application.properties on the same classpath don't conflict.
        Thread lpcoThread = new Thread(
                () -> new SpringApplicationBuilder(LpcoApplication.class)
                        .properties("spring.config.name=lpco")
                        .run(args),
                "lpco-starter"
        );

        Thread paymentThread = new Thread(
                () -> new SpringApplicationBuilder(PaymentApplication.class)
                        .properties("spring.config.name=payment")
                        .run(args),
                "payment-starter"
        );

        Thread ogaThread = new Thread(
                () -> new SpringApplicationBuilder(OgaApplication.class)
                        .properties("spring.config.name=oga")
                        .run(args),
                "oga-starter"
        );

        lpcoThread.setDaemon(false);
        paymentThread.setDaemon(false);
        ogaThread.setDaemon(false);

        System.out.println("=================================================");
        System.out.println(" Starting all microservice modules...");
        System.out.println("   LPCO Module    -> http://localhost:8081");
        System.out.println("   Payment Module -> http://localhost:8082");
        System.out.println("   OGA Module     -> http://localhost:8083");
        System.out.println("=================================================");

        // Start modules one-at-a-time with a short delay between each so that
        // the shared Logback LoggerContext (a JVM singleton) finishes its
        // initialization in the first thread before the next one touches it.
        // Logback init completes in well under a second; 1500 ms is safe.
        lpcoThread.start();
        Thread.sleep(1500);

        paymentThread.start();
        Thread.sleep(1500);

        ogaThread.start();

        lpcoThread.join();
        paymentThread.join();
        ogaThread.join();
    }
}
