package com.foliomind.search.api;

import com.foliomind.search.api.dto.SearchHit;
import com.foliomind.search.application.SearchService;
import com.foliomind.shared.security.CurrentUserProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Search endpoint (API spec §2). Ranks title matches above content matches; owner-scoped. */
@RestController
@RequestMapping("/api/v1/search")
public class SearchController {

    private final SearchService searchService;
    private final CurrentUserProvider currentUser;

    public SearchController(SearchService searchService, CurrentUserProvider currentUser) {
        this.searchService = searchService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public Map<String, Object> search(@RequestParam String q,
                                      @RequestParam(defaultValue = "50") int limit) {
        List<SearchHit> results = searchService.search(currentUser.requireUserId(), q, limit);
        return Map.of("query", q, "results", results);
    }
}
