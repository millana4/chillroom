package chillroom.repository;

import chillroom.entity.Podcast;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PodcastRepository extends JpaRepository<Podcast, Long> {
    @Override
    @EntityGraph(attributePaths = "owner")
    Page<Podcast> findAll(Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"owner", "episodes"})
    Optional<Podcast> findById(Long id);
}
