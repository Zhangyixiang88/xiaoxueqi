package com.eduresource.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.MultiMatchQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.TermQuery;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.eduresource.model.dto.SearchRequest;
import com.eduresource.model.entity.Resource;
import com.eduresource.model.entity.ResourceTag;
import com.eduresource.model.entity.SysCategory;
import com.eduresource.model.entity.SysTag;
import com.eduresource.model.entity.VideoTranscript;
import com.eduresource.model.entity.Work;
import com.eduresource.model.entity.WorkTag;
import com.eduresource.model.enums.ResourceStatus;
import com.eduresource.model.enums.TranscriptStatus;
import com.eduresource.model.vo.SearchResultListVO;
import com.eduresource.model.vo.SearchResultVO;
import com.eduresource.repository.ResourceRepository;
import com.eduresource.repository.ResourceTagRepository;
import com.eduresource.repository.SysCategoryRepository;
import com.eduresource.repository.SysTagRepository;
import com.eduresource.repository.VideoTranscriptRepository;
import com.eduresource.repository.WorkRepository;
import com.eduresource.repository.WorkTagRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.criteria.Predicate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SearchService {

    @Autowired(required = false)
    private ElasticsearchClient elasticsearchClient;

    private final ResourceRepository resourceRepository;
    private final WorkRepository workRepository;
    private final SysCategoryRepository sysCategoryRepository;
    private final SysTagRepository sysTagRepository;
    private final ResourceTagRepository resourceTagRepository;
    private final WorkTagRepository workTagRepository;
    private final VideoTranscriptRepository videoTranscriptRepository;

    private static final String ES_INDEX_RESOURCE = "resources";
    private static final String ES_INDEX_WORK = "works";
    private static final int DESCRIPTION_TRUNCATE_LENGTH = 200;

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Full-text search. Tries Elasticsearch first, falls back to MySQL LIKE.
     */
    public SearchResultListVO search(SearchRequest request) {
        if (elasticsearchClient != null) {
            try {
                return searchWithES(request);
            } catch (Exception e) {
                log.warn("ES search failed, falling back to MySQL: {}", e.getMessage());
            }
        }
        return searchWithMySQL(request);
    }

    // ==================== ES Search ====================

    private SearchResultListVO searchWithES(SearchRequest request) throws Exception {
        int from = request.getPage() * request.getSize();
        int size = request.getSize();

        BoolQuery.Builder boolBuilder = new BoolQuery.Builder();

        // Multi-match on title and description
        if (request.getKeyword() != null && !request.getKeyword().isBlank()) {
            Query multiMatch = MultiMatchQuery.of(m -> m
                    .query(request.getKeyword())
                    .fields("title^3", "description")
            )._toQuery();
            boolBuilder.must(multiMatch);
        }

        // Filters
        if (request.getCategoryId() != null) {
            Query catFilter = TermQuery.of(t -> t
                    .field("categoryId")
                    .value(request.getCategoryId())
            )._toQuery();
            boolBuilder.filter(catFilter);
        }

        if (request.getFileType() != null && !request.getFileType().isBlank()) {
            Query typeFilter = TermQuery.of(t -> t
                    .field("fileType")
                    .value(request.getFileType())
            )._toQuery();
            boolBuilder.filter(typeFilter);
        }

        if (request.getTagId() != null) {
            Query tagFilter = TermQuery.of(t -> t
                    .field("tags")
                    .value(request.getTagId())
            )._toQuery();
            boolBuilder.filter(tagFilter);
        }

        // Only PUBLISHED resources
        Query statusFilter = TermQuery.of(t -> t
                .field("status")
                .value("PUBLISHED")
        )._toQuery();
        boolBuilder.filter(statusFilter);

        SearchResponse<Map> response = elasticsearchClient.search(s -> s
                        .index(ES_INDEX_RESOURCE, ES_INDEX_WORK)
                        .query(q -> q.bool(boolBuilder.build()))
                        .from(from)
                        .size(size)
                        .highlight(h -> h
                                .fields("title", hf -> hf.preTags("<em>").postTags("</em>"))
                                .fields("description", hf -> hf.preTags("<em>").postTags("</em>"))
                        ),
                Map.class
        );

        List<SearchResultVO> results = new ArrayList<>();
        for (Hit<Map> hit : response.hits().hits()) {
            Map<String, Object> source = hit.source();
            if (source == null) continue;

            SearchResultVO vo = buildSearchResultFromES(source, hit);
            results.add(vo);
        }

        long totalHits = response.hits().total() != null ? response.hits().total().value() : 0;
        int totalPages = (int) Math.ceil((double) totalHits / request.getSize());

        return SearchResultListVO.builder()
                .content(results)
                .totalElements(totalHits)
                .totalPages(totalPages)
                .number(request.getPage())
                .size(request.getSize())
                .build();
    }

    @SuppressWarnings("unchecked")
    private SearchResultVO buildSearchResultFromES(Map<String, Object> source, Hit<Map> hit) {
        Long id = source.get("id") instanceof Number n ? n.longValue() : null;
        String title = (String) source.getOrDefault("title", "");
        String description = (String) source.getOrDefault("description", "");
        String fileType = (String) source.getOrDefault("fileType", "");
        String coverUrl = (String) source.getOrDefault("coverUrl", "");
        Long categoryId = source.get("categoryId") instanceof Number n ? n.longValue() : null;
        Long viewCount = source.get("viewCount") instanceof Number n ? n.longValue() : 0L;

        String createdAtStr = (String) source.get("createdAt");
        LocalDateTime createdAt = createdAtStr != null ? LocalDateTime.parse(createdAtStr) : null;

        String categoryName = null;
        if (categoryId != null) {
            categoryName = sysCategoryRepository.findById(categoryId)
                    .map(SysCategory::getName)
                    .orElse(null);
        }

        // Tags from source
        List<String> tags = Collections.emptyList();
        Object tagsObj = source.get("tags");
        if (tagsObj instanceof List) {
            tags = ((List<?>) tagsObj).stream()
                    .map(Object::toString)
                    .collect(Collectors.toList());
        }

        // Highlights
        Map<String, List<String>> highlights = new HashMap<>();
        if (hit.highlight() != null) {
            hit.highlight().forEach((field, snippets) -> {
                highlights.put(field, new ArrayList<>(snippets));
            });
        }

        // Truncate description
        String truncatedDesc = description;
        if (description != null && description.length() > DESCRIPTION_TRUNCATE_LENGTH) {
            truncatedDesc = description.substring(0, DESCRIPTION_TRUNCATE_LENGTH) + "...";
        }

        // Video segments
        List<Map<String, Object>> videoSegments = null;
        if ("video".equalsIgnoreCase(fileType) && id != null) {
            videoSegments = getVideoSegmentsForResource(id);
        }

        return SearchResultVO.builder()
                .id(id)
                .title(title)
                .description(truncatedDesc)
                .fileType(fileType)
                .coverUrl(coverUrl)
                .categoryName(categoryName)
                .tags(tags)
                .highlights(highlights.isEmpty() ? null : highlights)
                .videoSegments(videoSegments)
                .viewCount(viewCount)
                .createdAt(createdAt)
                .build();
    }

    private List<Map<String, Object>> getVideoSegmentsForResource(Long resourceId) {
        return videoTranscriptRepository.findByResourceId(resourceId)
                .filter(vt -> vt.getTranscriptText() != null && !vt.getTranscriptText().isBlank()
                        && vt.getStatus() == TranscriptStatus.COMPLETED)
                .map(vt -> {
                    try {
                        return objectMapper.readValue(vt.getSegments(),
                                new TypeReference<List<Map<String, Object>>>() {});
                    } catch (Exception e) {
                        log.warn("Failed to parse segments for resource {}: {}", resourceId, e.getMessage());
                        return Collections.<Map<String, Object>>emptyList();
                    }
                })
                .orElse(Collections.emptyList());
    }

    // ==================== MySQL Fallback Search ====================

    private SearchResultListVO searchWithMySQL(SearchRequest request) {
        String keyword = request.getKeyword();
        String likePattern = (keyword != null && !keyword.isBlank())
                ? "%" + keyword + "%"
                : null;

        // Search resources
        Specification<Resource> resourceSpec = buildResourceSpec(likePattern, request.getCategoryId(),
                request.getFileType(), request.getTagId());

        Pageable pageable = PageRequest.of(request.getPage(), request.getSize());
        Page<Resource> resourcePage = resourceRepository.findAll(resourceSpec, pageable);

        List<SearchResultVO> results = resourcePage.getContent().stream()
                .map(this::mapResourceToSearchResult)
                .collect(Collectors.toList());

        return SearchResultListVO.builder()
                .content(results)
                .totalElements(resourcePage.getTotalElements())
                .totalPages(resourcePage.getTotalPages())
                .number(request.getPage())
                .size(request.getSize())
                .build();
    }

    private Specification<Resource> buildResourceSpec(String likePattern, Long categoryId,
                                                       String fileType, Long tagId) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Only PUBLISHED
            predicates.add(cb.equal(root.get("status"), ResourceStatus.PUBLISHED));

            if (likePattern != null) {
                Predicate titleLike = cb.like(root.get("title"), likePattern);
                Predicate descLike = cb.like(root.get("description"), likePattern);
                predicates.add(cb.or(titleLike, descLike));
            }

            if (categoryId != null) {
                predicates.add(cb.equal(root.get("categoryId"), categoryId));
            }

            if (fileType != null && !fileType.isBlank()) {
                predicates.add(cb.equal(root.get("fileType"), fileType));
            }

            if (tagId != null) {
                jakarta.persistence.criteria.Subquery<Long> subquery = query.subquery(Long.class);
                jakarta.persistence.criteria.Root<ResourceTag> rtRoot = subquery.from(ResourceTag.class);
                subquery.select(rtRoot.get("resourceId"))
                        .where(cb.equal(rtRoot.get("tagId"), tagId));
                predicates.add(cb.in(root.get("id")).value(subquery));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private SearchResultVO mapResourceToSearchResult(Resource resource) {
        String categoryName = null;
        if (resource.getCategoryId() != null) {
            categoryName = sysCategoryRepository.findById(resource.getCategoryId())
                    .map(SysCategory::getName)
                    .orElse(null);
        }

        List<String> tags = resourceTagRepository.findByResourceId(resource.getId()).stream()
                .map(rt -> sysTagRepository.findById(rt.getTagId())
                        .map(SysTag::getName)
                        .orElse(null))
                .filter(t -> t != null)
                .collect(Collectors.toList());

        String truncatedDesc = resource.getDescription();
        if (truncatedDesc != null && truncatedDesc.length() > DESCRIPTION_TRUNCATE_LENGTH) {
            truncatedDesc = truncatedDesc.substring(0, DESCRIPTION_TRUNCATE_LENGTH) + "...";
        }

        List<Map<String, Object>> videoSegments = null;
        if ("video".equalsIgnoreCase(resource.getFileType())) {
            videoSegments = getVideoSegmentsForResource(resource.getId());
        }

        return SearchResultVO.builder()
                .id(resource.getId())
                .title(resource.getTitle())
                .description(truncatedDesc)
                .fileType(resource.getFileType())
                .coverUrl(resource.getCoverUrl())
                .categoryName(categoryName)
                .tags(tags)
                .videoSegments(videoSegments)
                .viewCount(resource.getViewCount())
                .createdAt(resource.getCreatedAt())
                .build();
    }

    // ==================== ES Indexing ====================

    @Transactional
    public void indexResource(Long resourceId) {
        if (elasticsearchClient == null) {
            log.debug("ES client not available, skipping index for resource {}", resourceId);
            return;
        }
        try {
            Resource resource = resourceRepository.findById(resourceId).orElse(null);
            if (resource == null) return;

            List<String> tags = getResourceTagNames(resourceId);

            Map<String, Object> doc = new HashMap<>();
            doc.put("id", resource.getId());
            doc.put("title", resource.getTitle());
            doc.put("description", resource.getDescription());
            doc.put("fileType", resource.getFileType());
            doc.put("categoryId", resource.getCategoryId());
            doc.put("coverUrl", resource.getCoverUrl());
            doc.put("tags", tags);
            doc.put("status", resource.getStatus().name());
            doc.put("viewCount", resource.getViewCount());
            doc.put("createdAt", resource.getCreatedAt() != null ? resource.getCreatedAt().toString() : null);

            elasticsearchClient.index(i -> i
                    .index(ES_INDEX_RESOURCE)
                    .id(String.valueOf(resourceId))
                    .document(doc)
            );
            log.info("Resource {} indexed to ES", resourceId);
        } catch (Exception e) {
            log.error("Failed to index resource {} to ES: {}", resourceId, e.getMessage());
        }
    }

    public void removeFromIndex(Long resourceId) {
        if (elasticsearchClient == null) return;
        try {
            elasticsearchClient.delete(d -> d
                    .index(ES_INDEX_RESOURCE)
                    .id(String.valueOf(resourceId))
            );
            log.info("Resource {} removed from ES index", resourceId);
        } catch (Exception e) {
            log.error("Failed to remove resource {} from ES: {}", resourceId, e.getMessage());
        }
    }

    public void indexWork(Long workId) {
        if (elasticsearchClient == null) {
            log.debug("ES client not available, skipping index for work {}", workId);
            return;
        }
        try {
            Work work = workRepository.findById(workId).orElse(null);
            if (work == null) return;

            List<String> tags = getWorkTagNames(workId);

            Map<String, Object> doc = new HashMap<>();
            doc.put("id", work.getId());
            doc.put("title", work.getTitle());
            doc.put("description", work.getDescription());
            doc.put("fileType", work.getWorkType().name());
            doc.put("categoryId", work.getCategoryId());
            doc.put("coverUrl", work.getCoverUrl());
            doc.put("tags", tags);
            doc.put("status", work.getStatus().name());
            doc.put("viewCount", work.getViewCount());
            doc.put("createdAt", work.getCreatedAt() != null ? work.getCreatedAt().toString() : null);

            elasticsearchClient.index(i -> i
                    .index(ES_INDEX_WORK)
                    .id(String.valueOf(workId))
                    .document(doc)
            );
            log.info("Work {} indexed to ES", workId);
        } catch (Exception e) {
            log.error("Failed to index work {} to ES: {}", workId, e.getMessage());
        }
    }

    public void removeWorkFromIndex(Long workId) {
        if (elasticsearchClient == null) return;
        try {
            elasticsearchClient.delete(d -> d
                    .index(ES_INDEX_WORK)
                    .id(String.valueOf(workId))
            );
            log.info("Work {} removed from ES index", workId);
        } catch (Exception e) {
            log.error("Failed to remove work {} from ES: {}", workId, e.getMessage());
        }
    }

    // ==================== Helpers ====================

    private List<String> getResourceTagNames(Long resourceId) {
        return resourceTagRepository.findByResourceId(resourceId).stream()
                .map(rt -> sysTagRepository.findById(rt.getTagId())
                        .map(SysTag::getName)
                        .orElse(null))
                .filter(t -> t != null)
                .collect(Collectors.toList());
    }

    private List<String> getWorkTagNames(Long workId) {
        return workTagRepository.findByWorkId(workId).stream()
                .map(wt -> sysTagRepository.findById(wt.getTagId())
                        .map(SysTag::getName)
                        .orElse(null))
                .filter(t -> t != null)
                .collect(Collectors.toList());
    }
}
