package com.example.data.catalog

import com.example.data.model.CefrLevel
import com.example.data.model.NativeExpression
import com.example.data.model.PronunciationDrill
import com.example.data.model.Scenario
import com.example.data.model.ThinkPrompt

object FluentlyCatalog {

    val scenarios: List<Scenario> = listOf(
        Scenario(
            id = "meeting_foreigner",
            title = "Meeting a Foreigner at a Café",
            category = "Social",
            cefrLevel = CefrLevel.A2,
            aiRole = "Alex, a friendly traveler visiting Jakarta for the first time",
            userGoal = "Strike up natural small talk and recommend local food or places.",
            openingLine = "Hey! Mind if I grab this chair? I love the vibe in here—are you from around here?",
            keyVocabulary = listOf("grab a seat", "local gem", "worth checking out", "what brings you here")
        ),
        Scenario(
            id = "introducing_yourself",
            title = "Confident Self-Introduction",
            category = "Everyday",
            cefrLevel = CefrLevel.A1,
            aiRole = "Maya, an international meetup host",
            userGoal = "Introduce your background, work, and hobbies smoothly without translating.",
            openingLine = "Welcome to the meetup! So glad you made it. Tell me a bit about yourself—what do you do?",
            keyVocabulary = listOf("based in", "really into", "on the side", "nice meeting you")
        ),
        Scenario(
            id = "ordering_food",
            title = "Ordering at a Bistro",
            category = "Travel",
            cefrLevel = CefrLevel.A2,
            aiRole = "Liam, an attentive waiter at a London bistro",
            userGoal = "Ask about dietary options, order confidently, and customize your meal.",
            openingLine = "Good evening! Welcome in. Have you had a chance to look over the menu, or can I start you off with a drink?",
            keyVocabulary = listOf("could I get", "on the side", "any recommendations", "allergic to")
        ),
        Scenario(
            id = "booking_hotel",
            title = "Hotel Check-In & Room Request",
            category = "Travel",
            cefrLevel = CefrLevel.B1,
            aiRole = "Clara, front desk manager at a boutique hotel in Melbourne",
            userGoal = "Confirm your reservation, ask for a quiet room, and request late checkout.",
            openingLine = "G'day! Welcome to Harbour View Hotel. Checking in today? Could I grab your name please?",
            keyVocabulary = listOf("under the name", "late checkout", "complimentary", "quieter floor")
        ),
        Scenario(
            id = "airport_checkin",
            title = "Airport Immigration & Boarding",
            category = "Travel",
            cefrLevel = CefrLevel.B1,
            aiRole = "Officer Patel at international border control",
            userGoal = "Answer purpose-of-visit and itinerary questions calmly and clearly.",
            openingLine = "Next please. Passport and boarding pass? What's the purpose of your trip today?",
            keyVocabulary = listOf("business conference", "staying for", "return flight", "connecting flight")
        ),
        Scenario(
            id = "job_interview",
            title = "International Job Interview",
            category = "Career",
            cefrLevel = CefrLevel.B2,
            aiRole = "Sarah, Senior Hiring Manager at a global product company",
            userGoal = "Answer behavioral questions using concrete impact and natural transitions.",
            openingLine = "Thanks for joining today! I really enjoyed reading your background. Could you walk me through a challenge you're proud of solving?",
            keyVocabulary = listOf("walk you through", "bottleneck", "cross-functional", "measurable impact")
        ),
        Scenario(
            id = "technical_interview",
            title = "Software Engineering System Design",
            category = "Tech",
            cefrLevel = CefrLevel.B2,
            aiRole = "David, Staff Engineer conducting a technical discussion",
            userGoal = "Explain trade-offs, architecture choices, and scalability clearly in English.",
            openingLine = "Let's dive right in. Suppose we're designing a real-time notification service for millions of mobile users—where would you start?",
            keyVocabulary = listOf("trade-off", "single point of failure", "latency budget", "graceful degradation")
        ),
        Scenario(
            id = "dev_standup",
            title = "Remote Engineering Standup",
            category = "Tech",
            cefrLevel = CefrLevel.B1,
            aiRole = "Elena, Tech Lead running the morning sync",
            userGoal = "Give a crisp update on yesterday's progress, today's plan, and a blocker.",
            openingLine = "Morning everyone! Ready for a quick round? You're up—how's the checkout API migration coming along?",
            keyVocabulary = listOf("wrapped up", "blocked on", "push a fix", "sync offline")
        ),
        Scenario(
            id = "business_meeting",
            title = "Global Product Strategy Meeting",
            category = "Business",
            cefrLevel = CefrLevel.B2,
            aiRole = "Marcus, VP of Product in a quarterly review",
            userGoal = "Propose a timeline adjustment diplomatically and align stakeholders.",
            openingLine = "Before we lock Q3 priorities, I wanted your candid take—is the current launch timeline realistic for your team?",
            keyVocabulary = listOf("on the same page", "push back", "scope creep", "realistic buffer")
        ),
        Scenario(
            id = "client_negotiation",
            title = "Client Scope & Pricing Negotiation",
            category = "Business",
            cefrLevel = CefrLevel.C1,
            aiRole = "Rachel, Enterprise Client Procurement Lead",
            userGoal = "Defend value without sounding defensive and propose a win-win package.",
            openingLine = "We love your proposal, honestly, but the pricing is about 20% over what we budgeted. What flexibility do we have here?",
            keyVocabulary = listOf("meet halfway", "phased rollout", "value driver", "ballpark figure")
        ),
        Scenario(
            id = "presentation_qa",
            title = "Handling Tough Presentation Q&A",
            category = "Business",
            cefrLevel = CefrLevel.C1,
            aiRole = "Dr. Chen, skeptical executive audience member",
            userGoal = "Buy thinking time gracefully and answer tough questions with poise.",
            openingLine = "Interesting numbers, though I'm skeptical about the retention assumptions in slide four. How confident are you in that forecast?",
            keyVocabulary = listOf("great question", "to put that in context", "conservative estimate", "follow up with")
        ),
        Scenario(
            id = "casual_friends",
            title = "Weekend Catch-Up with Friends",
            category = "Social",
            cefrLevel = CefrLevel.B1,
            aiRole = "Jordan, your close friend from university",
            userGoal = "Use relaxed contractions, slang, and lively follow-up reactions.",
            openingLine = "No way, it's been ages! How've you been? Tell me everything—how's work treating you lately?",
            keyVocabulary = listOf("it's been ages", "long story short", "can't complain", "count me in")
        )
    )

    val nativeExpressions: List<NativeExpression> = listOf(
        NativeExpression(
            id = "exp_1",
            category = "Greetings",
            textbookPhrase = "How are you?",
            naturalPhrase = "How's it going?",
            meaningId = "Apa kabar? / Gimana kabarnya? (santai tapi tetap sopan)",
            whenToUse = "Everyday greetings with coworkers, friends, baristas, or new acquaintances.",
            formality = "Casual–Neutral",
            exampleDialogue = "A: Hey, how's it going?\nB: Pretty good! Just grabbing my morning coffee.",
            pronunciationGuide = "/haʊz ɪt ˈɡoʊɪŋ/ — blend 'How's it' into 'How-zit'",
            alternatives = listOf("What's up?", "How have you been?", "How's everything?")
        ),
        NativeExpression(
            id = "exp_2",
            category = "Small Talk",
            textbookPhrase = "I am very busy with my work.",
            naturalPhrase = "I've been swamped lately.",
            meaningId = "Belakangan ini aku super sibuk / kewalahan kerjaan.",
            whenToUse = "When explaining why your schedule is packed without sounding robotic.",
            formality = "Casual–Workplace",
            exampleDialogue = "A: Did you catch the new show?\nB: Not yet—I've been totally swamped at work.",
            pronunciationGuide = "/aɪv bɪn swɑːmpt ˈleɪtli/",
            alternatives = listOf("My plate is pretty full.", "It's been hectic.", "I'm snowed under.")
        ),
        NativeExpression(
            id = "exp_3",
            category = "Workplace",
            textbookPhrase = "Let us make sure we understand the same thing.",
            naturalPhrase = "Let's make sure we're on the same page.",
            meaningId = "Yuk pastikan kita sepemahaman.",
            whenToUse = "During meetings, project kickoffs, or after clarifying requirements.",
            formality = "Professional",
            exampleDialogue = "A: Before we start coding, let's make sure we're on the same page on the API schema.",
            pronunciationGuide = "/ɒn ðə seɪm peɪdʒ/",
            alternatives = listOf("Let's align on this.", "Just to double-check we're aligned.")
        ),
        NativeExpression(
            id = "exp_4",
            category = "Technology",
            textbookPhrase = "I need to think about this and tell you later.",
            naturalPhrase = "Let me circle back to you on that.",
            meaningId = "Biar aku cek dulu nanti aku kabari balik soal itu.",
            whenToUse = "In tech meetings, standups, or client calls when you need time to verify details.",
            formality = "Professional",
            exampleDialogue = "A: Can we ship dark mode by Friday?\nB: Let me check with design and circle back to you this afternoon.",
            pronunciationGuide = "/ˈsɜːrkl bæk tuː juː/",
            alternatives = listOf("I'll get back to you on that.", "Let me follow up after I check.")
        ),
        NativeExpression(
            id = "exp_5",
            category = "Casual",
            textbookPhrase = "I very like playing football.",
            naturalPhrase = "I'm really into football.",
            meaningId = "Aku suka banget sama sepak bola.",
            whenToUse = "Talking naturally about hobbies, music, sports, or interests (avoids Indonesian 'sangat suka' -> 'very like').",
            formality = "Casual",
            exampleDialogue = "A: What do you do on weekends?\nB: I'm really into photography and hiking.",
            pronunciationGuide = "/aɪm ˈrɪəli ˈɪntuː/",
            alternatives = listOf("I'm a big fan of...", "I'm hooked on...", "I love...")
        ),
        NativeExpression(
            id = "exp_6",
            category = "Restaurants",
            textbookPhrase = "I want to buy one iced latte.",
            naturalPhrase = "Could I grab an iced latte?",
            meaningId = "Boleh pesan satu iced latte? (lebih sopan & alami daripada 'I want')",
            whenToUse = "Ordering at cafés, bakeries, and casual restaurants.",
            formality = "Polite–Casual",
            exampleDialogue = "A: Hi, what can I get for you?\nB: Hey! Could I grab an iced oat latte to go?",
            pronunciationGuide = "/kʊd aɪ ɡræb ən aɪst ˈlɑːteɪ/",
            alternatives = listOf("Can I get...", "I'll have...", "Could I do an iced latte?")
        ),
        NativeExpression(
            id = "exp_7",
            category = "Business",
            textbookPhrase = "Your idea is good, I agree with you.",
            naturalPhrase = "That makes total sense.",
            meaningId = "Itu masuk akal banget / setuju banget.",
            whenToUse = "Validating a teammate's reasoning in meetings or interviews.",
            formality = "Neutral–Professional",
            exampleDialogue = "A: We should cache the config locally to cut latency.\nB: Yeah, that makes total sense.",
            pronunciationGuide = "/ðæt meɪks ˈtoʊtl sens/",
            alternatives = listOf("Spot on.", "I'm with you on that.", "Fair point.")
        ),
        NativeExpression(
            id = "exp_8",
            category = "Job Interviews",
            textbookPhrase = "Let me explain my experience step by step.",
            naturalPhrase = "Let me walk you through it.",
            meaningId = "Biar aku jelaskan alurnya pelan-pelan ya.",
            whenToUse = "Presenting a project, answering behavioral interview questions, or demoing software.",
            formality = "Professional",
            exampleDialogue = "A: Tell me about your last app launch.\nB: Sure! Let me walk you through the problem and how we solved it.",
            pronunciationGuide = "/let miː wɔːk juː θruː ɪt/",
            alternatives = listOf("To give you the quick rundown...", "Here's how it played out...")
        ),
        NativeExpression(
            id = "exp_9",
            category = "Daily Activities",
            textbookPhrase = "I am going to sleep now because I am tired.",
            naturalPhrase = "I'm gonna call it a night.",
            meaningId = "Aku mau udahan dan tidur dulu malam ini.",
            whenToUse = "Wrapping up an evening hangout, call, or late work session.",
            formality = "Casual",
            exampleDialogue = "A: One more game?\nB: I'm beat—I think I'll call it a night.",
            pronunciationGuide = "/kɔːl ɪt ə naɪt/ — link 'call-it-a'",
            alternatives = listOf("I'm heading to bed.", "Time to hit the sack.", "Let's call it a day.")
        ),
        NativeExpression(
            id = "exp_10",
            category = "Travel",
            textbookPhrase = "I don't know where the station is. Can you help?",
            naturalPhrase = "Could you point me toward the station?",
            meaningId = "Boleh kasih tahu arah ke stasiun?",
            whenToUse = "Asking locals for directions politely when traveling abroad.",
            formality = "Polite",
            exampleDialogue = "A: Excuse me, could you point me toward the nearest subway entrance?",
            pronunciationGuide = "/pɔɪnt miː təˈwɔːrd/",
            alternatives = listOf("Am I headed the right way for...?", "How far is it from here?")
        ),
        NativeExpression(
            id = "exp_11",
            category = "Workplace",
            textbookPhrase = "I think we have a small problem.",
            naturalPhrase = "We ran into a bit of a snag.",
            meaningId = "Kita nemu sedikit kendala nih.",
            whenToUse = "Flagging an unexpected issue calmly without causing panic.",
            formality = "Professional–Friendly",
            exampleDialogue = "A: Ready to deploy?\nB: Almost—we ran into a bit of a snag with OAuth redirects.",
            pronunciationGuide = "/ræn ˈɪntuː ə bɪt əv ə snæɡ/",
            alternatives = listOf("We hit a small roadblock.", "Quick heads-up—there's a minor hiccup.")
        ),
        NativeExpression(
            id = "exp_12",
            category = "Relationships",
            textbookPhrase = "Thank you very much for helping me.",
            naturalPhrase = "I really appreciate it.",
            meaningId = "Aku beneran menghargai bantuanmu banget.",
            whenToUse = "Expressing genuine warmth to friends, mentors, or coworkers.",
            formality = "Warm–Universal",
            exampleDialogue = "A: I reviewed your resume and left comments.\nB: Seriously, I really appreciate it!",
            pronunciationGuide = "/ˈrɪəli əˈpriːʃieɪt ɪt/",
            alternatives = listOf("You're a lifesaver.", "Means a lot!", "Thanks a ton.")
        )
    )

    val pronunciationDrills: List<PronunciationDrill> = listOf(
        PronunciationDrill(
            id = "drill_th_voiceless",
            title = "Voiceless TH (/θ/) vs T",
            targetSound = "/θ/ (think, through, thirty)",
            indonesianNote = "Indonesian doesn't have /θ/, so it often turns into /t/ ('tink'). Place your tongue tip gently between your front teeth and blow air softly.",
            practiceSentence = "I think thirty-three thoughtful engineers worked through the night.",
            phoneticBreakdown = "/aɪ θɪŋk ˈθɜːrti θriː ˈθɔːtfəl/",
            stressWords = listOf("think", "thirty-three", "thoughtful", "through")
        ),
        PronunciationDrill(
            id = "drill_th_voiced",
            title = "Voiced TH (/ð/) vs D",
            targetSound = "/ð/ (this, that, they, smooth)",
            indonesianNote = "Avoid hard 'd' ('dis', 'dat'). Touch your tongue lightly to your upper teeth and vibrate your throat.",
            practiceSentence = "They gathered together to discuss this smooth transition.",
            phoneticBreakdown = "/ðeɪ ˈɡæðərd təˈɡeðər ... ðɪs smuːð/",
            stressWords = listOf("They", "gathered", "together", "smooth")
        ),
        PronunciationDrill(
            id = "drill_v_f",
            title = "Crisp V (/v/) vs F (/f/)",
            targetSound = "/v/ (very, voice, travel, live)",
            indonesianNote = "Indonesian speakers sometimes blend /v/ into /f/ or /p/. Rest your upper teeth on your lower lip and turn your voice ON.",
            practiceSentence = "Every evening, Vivian reviews five vivid voice recordings.",
            phoneticBreakdown = "/ˈevri ˈiːvnɪŋ ˈvɪviən rɪˈvjuːz faɪv ˈvɪvɪd vɔɪs/",
            stressWords = listOf("Every", "evening", "reviews", "vivid", "voice")
        ),
        PronunciationDrill(
            id = "drill_final_clusters",
            title = "Final Consonant Endings (-ed / -s / -t)",
            targetSound = "Final stops & clusters (worked, asks, fast)",
            indonesianNote = "Don't drop the final consonant! 'Worked' ends with a crisp /t/ (/wɜːrkt/), not 'wor-ked' (2 syllables).",
            practiceSentence = "She worked fast, fixed six bugs, and shipped the latest build.",
            phoneticBreakdown = "/wɜːrkt fæst fɪkst sɪks bʌɡz ʃɪpt/",
            stressWords = listOf("worked", "fixed", "bugs", "shipped", "latest")
        ),
        PronunciationDrill(
            id = "drill_word_stress",
            title = "Rhythm & Multi-Syllable Word Stress",
            targetSound = "Primary Stress Contrast",
            indonesianNote = "English is stress-timed, not syllable-timed. Make the stressed syllable longer, louder, and slightly higher in pitch.",
            practiceSentence = "Our development team delivered an international product.",
            phoneticBreakdown = "de-VEL-op-ment · de-LI-vered · in-ter-NA-tion-al · PRO-duct · /dɪˈveləpmənt · dɪˈlɪvərd · ˌɪntərˈnæʃənl · ˈprɑːdʌkt/",
            stressWords = listOf("deVELopment", "deLIVered", "interNAtional", "PROduct")
        ),
        PronunciationDrill(
            id = "drill_connected_speech",
            title = "Natural Connected Speech & Linking",
            targetSound = "Linking words smoothly",
            indonesianNote = "Native speakers link consonant endings to the next vowel: 'kind of' -> 'kinda', 'check it out' -> 'che-ki-dout'.",
            practiceSentence = "Let's check it out and figure out what kind of plan works best.",
            phoneticBreakdown = "/tʃek-ɪt-aʊt · ˈfɪɡjər-aʊt · ˈkaɪndə/",
            stressWords = listOf("check it out", "figure out", "kind of", "works best")
        )
    )

    val thinkPrompts: List<ThinkPrompt> = listOf(
        ThinkPrompt(
            id = "think_scene_cafe",
            category = "Describe a Picture",
            title = "Cozy Rainy Café",
            instruction = "Look at the scene and describe everything you see out loud in English for 45 seconds—colors, mood, people, and what might happen next.",
            defaultScenePrompt = "A warm cozy artisan coffee shop window on a rainy evening in London, steaming ceramic latte cup on an oak table, soft amber pendant lamps, blurred rain streaks and city lights outside, cinematic photography",
            cefrLevel = CefrLevel.A2
        ),
        ThinkPrompt(
            id = "think_scene_office",
            category = "Describe a Picture",
            title = "Global Startup Brainstorm",
            instruction = "Imagine you are in this room. Describe the team's energy, the workspace, and what project they might be launching.",
            defaultScenePrompt = "A bright modern minimalist tech studio overlooking a city skyline at sunrise, diverse software engineers sketching architecture on a glass whiteboard, sleek laptops and warm wood accents, editorial photography",
            cefrLevel = CefrLevel.B1
        ),
        ThinkPrompt(
            id = "think_scene_market",
            category = "Describe a Picture",
            title = "Bustling Street Night Market",
            instruction = "Describe the sights, smells, and atmosphere directly in English without translating from Indonesian.",
            defaultScenePrompt = "A vibrant Southeast Asian street food night market with glowing warm lanterns, steaming woks, colorful fresh tropical fruit stalls, lively travelers smiling, crisp photorealistic evening lighting",
            cefrLevel = CefrLevel.B1
        ),
        ThinkPrompt(
            id = "think_daily_routine",
            category = "Explain Daily Activity",
            title = "Narrate Your Morning",
            instruction = "Explain your morning routine step-by-step using natural connectors like 'first off', 'right after that', and 'by the time'.",
            defaultScenePrompt = "A sunlit minimalist bedroom desk with morning sunlight, an open notebook, coffee mug, and headphones, calm inspiring atmosphere",
            cefrLevel = CefrLevel.A2
        ),
        ThinkPrompt(
            id = "think_opinion",
            category = "Express Opinion",
            title = "Remote Work vs. Office",
            instruction = "State your opinion clearly in 3–5 sentences: give one strong reason, one trade-off, and a quick conclusion.",
            defaultScenePrompt = "Split visual contrast of a calm home workspace with plants on one side and a vibrant collaborative modern office lounge on the other, clean architectural photography",
            cefrLevel = CefrLevel.B2
        ),
        ThinkPrompt(
            id = "think_story",
            category = "Tell a Story",
            title = "Unexpected Travel Detour",
            instruction = "Invent a 60-second story about missing a train in a foreign city and turning it into an unforgettable adventure.",
            defaultScenePrompt = "A dramatic European train station platform at golden hour with warm sunbeams through arched glass ceilings, vintage clock, traveler with backpack looking at departure board",
            cefrLevel = CefrLevel.B2
        )
    )

    val assessmentQuestions: List<String> = listOf(
        "Introduce yourself and tell me what you enjoy doing outside of work or study.",
        "Describe a memorable trip, project, or challenge you experienced recently—what happened and how did you handle it?",
        "Some people prefer working remotely while others prefer being in an office. What's your perspective and why?"
    )
}
