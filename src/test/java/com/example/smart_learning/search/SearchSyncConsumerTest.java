package com.example.smart_learning.search;

import com.example.smart_learning.search.service.SearchIndexService;
import com.example.smart_learning.search.sync.SearchSyncConsumer;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class SearchSyncConsumerTest {

    private final SearchIndexService indexService = mock(SearchIndexService.class);
    private final SearchSyncConsumer consumer = new SearchSyncConsumer(new ObjectMapper(), indexService);

    @Test
    void courseInsertAndUpdateIndexCourse() throws Exception {
        consumer.consume("""
                {"database":"smart_learning","table":"course","type":"INSERT",
                 "data":[{"id":"12","title":"新课程"}]}
                """);
        consumer.consume("""
                {"database":"smart_learning","table":"course","type":"UPDATE",
                 "data":[{"id":"12","title":"改名后的课程"}],"old":[{"title":"新课程"}]}
                """);
        verify(indexService, times(2)).indexCourse(12L);
    }

    @Test
    void courseDeleteDeletesCourse() throws Exception {
        consumer.consume("""
                {"database":"smart_learning","table":"course","type":"DELETE",
                 "data":[{"id":"12","title":"被删课程"}]}
                """);
        verify(indexService).deleteCourse(12L);
    }

    @Test
    void universityInsertUpdateAndDelete() throws Exception {
        consumer.consume("""
                {"database":"smart_learning","table":"university","type":"UPDATE",
                 "data":[{"id":"3","name":"复旦大学"}]}
                """);
        consumer.consume("""
                {"database":"smart_learning","table":"university","type":"DELETE",
                 "data":[{"id":"5","name":"被删院校"}]}
                """);
        verify(indexService).indexUniversity(3L);
        verify(indexService).deleteUniversity(5L);
    }

    @Test
    void universityMajorChangeRebuildsUniversityDocument() throws Exception {
        consumer.consume("""
                {"database":"smart_learning","table":"university_major","type":"INSERT",
                 "data":[{"id":"9","university_id":"3","name":"新闻传播学"}]}
                """);
        consumer.consume("""
                {"database":"smart_learning","table":"university_major","type":"DELETE",
                 "data":[{"id":"9","university_id":"3"}]}
                """);
        verify(indexService, times(2)).indexUniversity(3L);
    }

    @Test
    void duplicateIdsInOneMessageAreRebuiltOnce() throws Exception {
        consumer.consume("""
                {"database":"smart_learning","table":"course","type":"UPDATE",
                 "data":[{"id":"7"},{"id":"7"}]}
                """);
        verify(indexService, times(1)).indexCourse(7L);
    }

    @Test
    void ddlUnknownTableAndMalformedPayloadAreIgnored() {
        consumer.consume("{\"table\":\"course\",\"type\":\"DDL\",\"data\":[]}");
        consumer.consume("{\"table\":\"orders\",\"type\":\"INSERT\",\"data\":[{\"id\":\"1\"}]}");
        consumer.consume("{\"table\":\"course\",\"type\":\"INSERT\",\"data\":[{\"id\":\"abc\"}]}");
        consumer.consume("not json");
        verifyNoInteractions(indexService);
    }
}
