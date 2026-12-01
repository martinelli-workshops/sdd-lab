package ch.martinelli.edu.hrs.guest.domain;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Guests, identified by their email address.
 */
@Service
@Transactional(readOnly = true)
public class GuestService {

    private final GuestRepository repository;

    public GuestService(GuestRepository repository) {
        this.repository = repository;
    }

    /**
     * UC-002 step 9: records the guest with the email address in the caller's transaction and
     * returns its id — the existing guest with the entered names, or a new guest.
     */
    // UC-002 BR-002: The email identifies the guest; names are replaced.
    @Transactional(propagation = Propagation.MANDATORY)
    public long record(String firstName, String lastName, String email) {
        Optional<Long> existing = repository.findIdByEmail(email);
        if (existing.isPresent()) {
            repository.updateName(existing.get(), firstName, lastName);
            return existing.get();
        }
        return repository.insert(firstName, lastName, email);
    }

}
