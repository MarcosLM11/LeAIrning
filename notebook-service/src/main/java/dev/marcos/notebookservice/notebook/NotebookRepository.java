package dev.marcos.notebookservice.notebook;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface NotebookRepository extends JpaRepository<Notebook, UUID> {

    List<Notebook> findByOwnerIdOrderByCreatedAtDesc(String ownerId);

    Optional<Notebook> findByIdAndOwnerId(UUID id, String ownerId);

}
