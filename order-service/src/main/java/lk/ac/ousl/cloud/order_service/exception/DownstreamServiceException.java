package lk.ac.ousl.cloud.order_service.exception;

/** Another microservice is down, slow (timeout) or returned an unexpected error. */
public class DownstreamServiceException extends RuntimeException {

    public DownstreamServiceException(String service, Throwable cause) {
        super(service + " is unavailable, please try again", cause);
    }
}
