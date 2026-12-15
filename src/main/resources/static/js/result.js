
document.addEventListener("DOMContentLoaded", async () => {

    const loading = document.getElementById("loadingMessage");
    const error = document.getElementById("errorMessage");
    const content = document.getElementById("resultContent");

    const findingsContainer =
        document.getElementById("findingsContainer");

    const recommendationsContainer =
        document.getElementById("recommendationsContainer");

    const aiAdvisorSection =
        document.getElementById("aiAdvisorSection");
    const aiProviderBadge =
        document.getElementById("aiProviderBadge");
    const aiExecutiveSummary =
        document.getElementById("aiExecutiveSummary");
    const aiRiskExplanation =
        document.getElementById("aiRiskExplanation");
    const aiActionsList =
        document.getElementById("aiActionsList");
    const aiTipsList =
        document.getElementById("aiTipsList");
    const refreshAiButton =
        document.getElementById("refreshAiButton");

    let currentAssessmentId = null;

    function renderListItems(listElement, items, emptyMessage) {
        if (!listElement) return;
        listElement.replaceChildren();

        const values = Array.isArray(items) && items.length > 0
            ? items
            : [emptyMessage];

        values.forEach(text => {
            const li = document.createElement("li");
            li.textContent = text;
            listElement.appendChild(li);
        });
    }

    function renderAiAnalysis(aiAnalysis) {
        if (!aiAdvisorSection) return;

        if (!aiAnalysis) {
            aiAdvisorSection.hidden = true;
            return;
        }

        aiAdvisorSection.hidden = false;

        if (aiProviderBadge) {
            const isGemini =
                String(aiAnalysis.provider || "").toUpperCase() === "GEMINI"
                && !aiAnalysis.fallbackUsed;

            aiProviderBadge.textContent = isGemini
                ? `Gemini AI (${aiAnalysis.model || "free tier"})`
                : "Offline AI Advisor (Free Built-in)";

            aiProviderBadge.className = isGemini
                ? "ai-badge ai-badge-gemini"
                : "ai-badge ai-badge-offline";
        }

        if (aiExecutiveSummary) {
            aiExecutiveSummary.textContent = aiAnalysis.executiveSummary || "";
        }

        if (aiRiskExplanation) {
            aiRiskExplanation.textContent = aiAnalysis.riskExplanation || "";
        }

        renderListItems(
            aiActionsList,
            aiAnalysis.prioritizedActions,
            "Review the detected findings and follow the recommended steps below."
        );

        renderListItems(
            aiTipsList,
            aiAnalysis.preventiveTips,
            "Keep your software updated and enable multi-factor authentication."
        );
    }

    // Hide loading message
    function hideLoading() {
        if (loading) {
            loading.hidden = true;
            loading.style.display = "none";
        }
    }

    // Display assessment content
    function showContent() {
        if (content) {
            content.hidden = false;
            content.style.display = "block";
        }
    }

    // Create a result card
    function addItem(container, title, description, extra) {

        if (!container) return;

        const card = document.createElement("div");
        card.className = "result-item";

        const heading = document.createElement("h3");
        heading.textContent = title || "Security information";
        card.appendChild(heading);

        if (description) {
            const paragraph = document.createElement("p");
            paragraph.textContent = description;
            card.appendChild(paragraph);
        }

        if (extra) {
            const paragraph = document.createElement("p");
            paragraph.textContent = extra;
            card.appendChild(paragraph);
        }

        container.appendChild(card);
    }

    // Hide technical information from the customer report
    function hideTechnicalSections() {

        const technicalIds = [
            "rulesContainer",
            "answersContainer"
        ];

        technicalIds.forEach(id => {

            const element = document.getElementById(id);

            if (element) {
                const section = element.closest(".result-section");

                if (section) {
                    section.hidden = true;
                }
            }
        });

        const technicalStats = [
            "matchedRuleCount",
            "findingCount"
        ];

        technicalStats.forEach(id => {

            const element = document.getElementById(id);

            if (element) {
                const card = element.closest(".result-stat-card");

                if (card) {
                    card.hidden = true;
                }
            }
        });

        const assessmentReference =
            document.querySelector(".assessment-reference");

        if (assessmentReference) {
            assessmentReference.hidden = true;
        }
    }

    try {

        // Retrieve the latest submitted assessment
        const saved = sessionStorage.getItem(
            "cybershieldLatestAssessment"
        );

        if (!saved) {
            throw new Error(
                "No recent assessment was found. Please submit a new assessment."
            );
        }

        const submitted = JSON.parse(saved);

        if (!submitted.assessmentId) {
            throw new Error(
                "The assessment ID is missing. Please submit another assessment."
            );
        }

        // Retrieve assessment details from backend
        const response = await fetch(
            `/api/user/assessments/${submitted.assessmentId}`,
            {
                credentials: "include"
            }
        );

        if (response.status === 401 || response.status === 403) {
            window.location.href = "/login.html";
            return;
        }

        if (!response.ok) {
            throw new Error(
                "Unable to retrieve assessment details."
            );
        }

        const data = await response.json();
        currentAssessmentId = data.assessmentId || submitted.assessmentId;

        renderAiAnalysis(data.aiAnalysis);

        // Display overall risk level
        const riskLevel =
            document.getElementById("riskLevel");

        const risk = String(
            data.overallRiskLevel || ""
        ).toUpperCase();

        if (riskLevel) {

            riskLevel.textContent = risk || "NOT AVAILABLE";

            riskLevel.className =
                "risk-" + risk.toLowerCase();
        }

        // Display a simple customer-friendly summary
        const summaryElement =
            document.getElementById("assessmentSummary");

        if (summaryElement) {

            if (risk === "LOW") {

                summaryElement.textContent =
                    "No significant security risks were identified from the information you submitted. Continue practising good cybersecurity habits.";

            } else if (risk === "MEDIUM") {

                summaryElement.textContent =
                    "Some potential security concerns were identified. Review the findings and follow the recommended actions.";

            } else if (risk === "HIGH" || risk === "CRITICAL") {

                summaryElement.textContent =
                    "Your assessment identified serious potential security concerns. Review the findings and take the recommended protective actions.";

            } else {

                summaryElement.textContent =
                    "Your security assessment is complete. Review the findings and recommended actions below.";
            }
        }

        // Display detected threats
        if (findingsContainer) {

            findingsContainer.replaceChildren();

            if (!data.findings || data.findings.length === 0) {

                addItem(
                    findingsContainer,
                    "No specific threats detected",
                    "Based on the information you submitted, no configured threat indicators were identified. Continue following good cybersecurity practices."
                );

            } else {

                data.findings.forEach(finding => {

                    addItem(
                        findingsContainer,
                        finding.title,
                        finding.description
                    );

                });
            }
        }

        // Display recommendations in the existing HTML section
        if (recommendationsContainer) {

            recommendationsContainer.replaceChildren();

            if (!data.recommendations || data.recommendations.length === 0) {

                addItem(
                    recommendationsContainer,
                    "Stay alert",
                    "Be cautious when receiving unexpected messages, links, attachments or requests for personal information."
                );

            } else {

                data.recommendations.forEach((recommendation, index) => {

                    addItem(
                        recommendationsContainer,
                        recommendation.title || `Recommended action ${index + 1}`,
                        recommendation.description,
                        recommendation.actionSteps
                    );

                });
            }
        }

        // Hide unnecessary technical information
        hideTechnicalSections();

        // Hide loading and display results
        hideLoading();
        showContent();

    } catch (exception) {

        hideLoading();

        if (error) {
            error.textContent = exception.message;
            error.hidden = false;
            error.style.display = "block";
        }

    }

    if (refreshAiButton) {
        refreshAiButton.addEventListener("click", async () => {
            if (!currentAssessmentId) return;

            const originalText = refreshAiButton.textContent;
            refreshAiButton.disabled = true;
            refreshAiButton.textContent = "Generating AI insights...";

            try {
                const response = await fetch(
                    `/api/user/assessments/${currentAssessmentId}/ai-analysis`,
                    {
                        method: "POST",
                        credentials: "include"
                    }
                );

                if (response.status === 401 || response.status === 403) {
                    window.location.href = "/login.html";
                    return;
                }

                if (!response.ok) {
                    throw new Error("Unable to refresh AI insights.");
                }

                const updatedAi = await response.json();
                renderAiAnalysis(updatedAi);
            } catch (err) {
                if (error) {
                    error.textContent = err.message;
                    error.hidden = false;
                    error.style.display = "block";
                }
            } finally {
                refreshAiButton.disabled = false;
                refreshAiButton.textContent = originalText;
            }
        });
    }

    // Logout functionality
    const logoutButton =
        document.getElementById("logoutButton");

    if (logoutButton) {

        logoutButton.addEventListener("click", async () => {

            try {

                await fetch("/api/auth/logout", {
                    method: "POST",
                    credentials: "include"
                });

            } finally {

                sessionStorage.removeItem(
                    "cybershieldLatestAssessment"
                );

                window.location.href = "/login.html";
            }
        });
    }

});
