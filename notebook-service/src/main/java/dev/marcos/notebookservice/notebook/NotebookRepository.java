package dev.marcos.notebookservice.notebook;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface NotebookRepository extends JpaRepository<Notebook, UUID> {

    Page<Notebook> findByOwnerId(String ownerId, Pageable pageable);

    Optional<Notebook> findByIdAndOwnerId(UUID id, String ownerId);
}
