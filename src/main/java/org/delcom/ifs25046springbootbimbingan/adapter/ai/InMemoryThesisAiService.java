package org.delcom.ifs25046springbootbimbingan.adapter.ai;

import org.delcom.ifs25046springbootbimbingan.domain.entity.AiSuggestion;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IThesisAiService;

import java.util.List;

/** Implementasi palsu untuk test/CI: tidak memanggil API AI sungguhan. */
public class InMemoryThesisAiService implements IThesisAiService {
    private final List<AiSuggestion> canned;

    public InMemoryThesisAiService(List<AiSuggestion> canned) {
        this.canned = List.copyOf(canned);
    }

    @Override
    public List<AiSuggestion> generateSuggestions(String prompt) {
        return canned;
    }
}
