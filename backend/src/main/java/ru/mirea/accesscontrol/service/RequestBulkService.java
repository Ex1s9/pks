package ru.mirea.accesscontrol.service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import ru.mirea.accesscontrol.dto.request.RequestDtos.BulkError;
import ru.mirea.accesscontrol.dto.request.RequestDtos.BulkOperation;
import ru.mirea.accesscontrol.dto.request.RequestDtos.BulkRequest;
import ru.mirea.accesscontrol.dto.request.RequestDtos.BulkResponse;
import ru.mirea.accesscontrol.error.ApiException;

@Service
public class RequestBulkService {
    private final RequestService requests;

    public RequestBulkService(RequestService requests) {
        this.requests = requests;
    }

    public BulkResponse apply(BulkRequest body, Authentication authentication) {
        validate(body);
        List<UUID> successes = new ArrayList<>();
        List<BulkError> errors = new ArrayList<>();
        for (UUID id : body.ids()) {
            try {
                requests.applyBulkOperation(id, body, authentication);
                successes.add(id);
            } catch (ApiException ex) {
                errors.add(new BulkError(id, ex.getMessage()));
            } catch (RuntimeException ex) {
                errors.add(new BulkError(id, "Operation failed"));
            }
        }
        return new BulkResponse(successes, errors);
    }

    private void validate(BulkRequest body) {
        if (body.operation() == BulkOperation.CHANGE_STATUS && body.status() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "status is required for CHANGE_STATUS");
        }
        if ((body.operation() == BulkOperation.ADD_TAG || body.operation() == BulkOperation.REMOVE_TAG)
                && (body.tag() == null || body.tag().isBlank())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "tag is required for tag operation");
        }
    }
}
