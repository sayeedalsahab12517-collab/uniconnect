package com.uniconnect.service;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Background job that marks approved appointments as COMPLETED once their time has passed.
 */
// OOP[Multithreading]: ScheduledExecutorService runs this Runnable on its own daemon thread every minute
public class AppointmentCompletionTask implements Runnable {
    private static final Logger LOG = Logger.getLogger(AppointmentCompletionTask.class.getName());

    private final AppointmentService appointmentService;
    private ScheduledExecutorService executor;

    /**
     * Creates the task.
     *
     * @param appointmentService the service that completes appointments
     */
    public AppointmentCompletionTask(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    /**
     * Starts the schedule: first run after one minute, then every minute.
     */
    public synchronized void start() {
        if (executor != null) {
            return;
        }
        // OOP[Nested Classes]: anonymous ThreadFactory gives the worker thread a name and makes it a daemon
        executor = Executors.newSingleThreadScheduledExecutor(new java.util.concurrent.ThreadFactory() {
            @Override
            public Thread newThread(Runnable runnable) {
                Thread thread = new Thread(runnable, "appointment-completion");
                thread.setDaemon(true);
                return thread;
            }
        });
        executor.scheduleWithFixedDelay(this, 1, 1, TimeUnit.MINUTES);
    }

    /**
     * Stops the schedule.
     */
    public synchronized void stop() {
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }

    @Override
    public void run() {
        try {
            int completed = appointmentService.completePastAppointments();
            if (completed > 0) {
                LOG.log(Level.INFO, "Completed {0} past appointment(s)", completed);
            }
        } catch (RuntimeException e) {
            // OOP[Exception Handling]: a failed run is logged and the schedule keeps going
            LOG.log(Level.WARNING, "Completing past appointments failed", e);
        }
    }
}
