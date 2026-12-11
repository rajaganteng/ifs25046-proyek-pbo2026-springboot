package org.delcom.ifs25046springbootbimbingan.domain.repository;

import org.delcom.ifs25046springbootbimbingan.domain.entity.AiSuggestion;

import java.util.List;

/** Port AI: prompt -> daftar saran revisi. Implementasi HTTP ada di adapter/ai. */
public interface IThesisAiService {
    List<AiSuggestion> generateSuggestions(String prompt);
}
