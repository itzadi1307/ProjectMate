/**
 * Smart Project Team Formation System
 * Production Web Application Logic & Connected Java REST Engine
 * 
 * Features:
 * - Direct connection to Java REST Backend (`BackendServer.java`) & MySQL database
 * - Exact mathematical skill matching algorithm (Match% = (Matching / Required) * 100)
 * - Standardized technology dictionary (100+ normalized technologies)
 * - Creator skill gap detection & team skills coverage tracking
 * - Team capacity enforcement (Automatic "Team Formed" transitions)
 * - Duplicate request prevention & status lifecycle (Pending -> Accepted / Rejected)
 * - Real-time MySQL synchronization for profiles, projects, requests, and statistics
 */

(function () {
    'use strict';

    // ==========================================
    // 1. STANDARDIZED TECHNOLOGY DICTIONARY
    // ==========================================
    const TECH_DICTIONARY = [
        // Programming Languages
        "Java", "Python", "C", "C++", "C#", "JavaScript", "TypeScript", "PHP", "Ruby", "Swift", 
        "Kotlin", "Go", "Rust", "Dart", "R", "Scala", "Perl", "Shell", "Bash", "PowerShell", "Lua", "Matlab",
        "HTML", "CSS", "Sass", "Less", "SQL", "PL/SQL",
        // Databases & Storage
        "MySQL", "PostgreSQL", "MongoDB", "Redis", "SQLite", "Oracle", "SQL Server", "MariaDB", 
        "Cassandra", "Neo4j", "DynamoDB", "Firebase", "Firestore", "Supabase", "Prisma",
        // Frontend Frameworks & UI
        "React", "Angular", "Vue", "Next.js", "Svelte", "Redux", "Bootstrap", "Tailwind CSS", 
        "Material UI", "Vite", "Three.js", "WebGL", "Figma", "UI/UX",
        // Backend Frameworks & Runtimes
        "Node.js", "Express", "NestJS", "Spring Boot", "Hibernate", "Django", "Flask", "FastAPI", 
        "ASP.NET", "Laravel", "Ruby on Rails",
        // Cloud & DevOps
        "Docker", "Kubernetes", "AWS", "Azure", "GCP", "Git", "GitHub", "GitLab", "Linux", "Ubuntu", 
        "DevOps", "CI/CD", "Jenkins", "Terraform", "Ansible", "Nginx", "Apache", "Postman", 
        "REST API", "GraphQL", "Microservices", "Apache Kafka", "RabbitMQ", "Selenium", "JUnit",
        // AI / ML / Data Science
        "Machine Learning", "Deep Learning", "Artificial Intelligence", "Computer Vision", 
        "NLP", "Data Science", "Statistics", "OpenCV", "Generative AI", "LLM", "TensorFlow", 
        "PyTorch", "Keras", "Scikit-learn", "Pandas", "NumPy", "Matplotlib", "Tableau", "Power BI", 
        "Hadoop", "Spark", "DSA",
        // Mobile, IoT & Hardware
        "Android", "iOS", "Flutter", "React Native", "SwiftUI", "IoT", "Internet of Things", 
        "Arduino", "Raspberry Pi", "GPS", "GSM", "Embedded Systems", "Robotics", "Sensors", 
        "Microcontrollers", "ESP32",
        // Cybersecurity & Blockchain
        "Cybersecurity", "Ethical Hacking", "Cryptography", "Network Security", "Blockchain", 
        "Solidity", "Web3", "Ethereum", "Smart Contracts"
    ];

    // Canonical map for case-insensitive lookup
    const CANONICAL_TECH_MAP = new Map();
    TECH_DICTIONARY.forEach(tech => {
        CANONICAL_TECH_MAP.set(tech.toLowerCase().trim(), tech);
    });

    // Aliases mapping common abbreviations and variants to canonical names
    const TECH_ALIASES = {
        "js": "JavaScript",
        "ts": "TypeScript",
        "py": "Python",
        "cpp": "C++",
        "csharp": "C#",
        "golang": "Go",
        "html5": "HTML",
        "css3": "CSS",
        "postgres": "PostgreSQL",
        "mongo": "MongoDB",
        "reactjs": "React",
        "react.js": "React",
        "nextjs": "Next.js",
        "vuejs": "Vue",
        "vue.js": "Vue",
        "angularjs": "Angular",
        "nodejs": "Node.js",
        "node": "Node.js",
        "expressjs": "Express",
        "express.js": "Express",
        "springboot": "Spring Boot",
        "spring": "Spring Boot",
        "dotnet": "ASP.NET",
        ".net": "ASP.NET",
        "ml": "Machine Learning",
        "ai": "Artificial Intelligence",
        "dl": "Deep Learning",
        "cv": "Computer Vision",
        "genai": "Generative AI",
        "llm": "LLM",
        "k8s": "Kubernetes",
        "aws": "AWS",
        "gcp": "GCP",
        "dsa": "DSA",
        "tailwind": "Tailwind CSS",
        "tailwindcss": "Tailwind CSS",
        "mui": "Material UI",
        "embedded": "Embedded Systems"
    };
    Object.keys(TECH_ALIASES).forEach(alias => {
        CANONICAL_TECH_MAP.set(alias.toLowerCase(), TECH_ALIASES[alias]);
    });

    function isRecognizedSkill(skill) {
        if (!skill || typeof skill !== 'string') return false;
        const clean = skill.trim().toLowerCase();
        return CANONICAL_TECH_MAP.has(clean);
    }

    function resolveCanonicalSkill(skill) {
        if (!skill || typeof skill !== 'string') return null;
        const clean = skill.trim().toLowerCase();
        return CANONICAL_TECH_MAP.get(clean) || null;
    }

    function validateSkillsInput(skillsString) {
        if (!skillsString || typeof skillsString !== 'string') {
            return { isValid: true, validSkills: [], invalidSkills: [], canonicalSkillsStr: "" };
        }
        const tokens = skillsString.split(',').map(s => s.trim()).filter(s => s.length > 0);
        const validSkills = [];
        const invalidSkills = [];

        tokens.forEach(tok => {
            const canonical = resolveCanonicalSkill(tok);
            if (canonical) {
                if (!validSkills.some(v => v.toLowerCase() === canonical.toLowerCase())) {
                    validSkills.push(canonical);
                }
            } else {
                if (!invalidSkills.some(inv => inv.toLowerCase() === tok.toLowerCase())) {
                    invalidSkills.push(tok);
                }
            }
        });

        return {
            isValid: invalidSkills.length === 0,
            validSkills: validSkills,
            invalidSkills: invalidSkills,
            canonicalSkillsStr: validSkills.join(', ')
        };
    }

    function normalizeSkills(skillsString) {
        if (!skillsString || typeof skillsString !== 'string') return [];
        return skillsString
            .split(',')
            .map(s => s.trim())
            .filter(s => s.length > 0)
            .map(s => resolveCanonicalSkill(s))
            .filter(Boolean);
    }

    // ==========================================
    // 2. SKILL MATCHING & GAP ALGORITHMS
    // ==========================================
    const SkillMatcher = {
        /**
         * Calculates skill match percentage between candidate skills and required skills
         * Formula: Score = (Matching Skills / Total Required Skills) * 100
         * Eligibility threshold: >= 50%
         */
        calculateMatch(candidateSkillsStr, requiredSkillsStr) {
            const candidateSkills = normalizeSkills(candidateSkillsStr);
            const requiredSkills = normalizeSkills(requiredSkillsStr);

            if (requiredSkills.length === 0) {
                return {
                    score: 100.0,
                    matchingSkills: [],
                    missingSkills: [],
                    isEligible: true
                };
            }

            const candidateLowerSet = new Set(candidateSkills.map(s => s.toLowerCase()));
            const matching = [];
            const missing = [];

            requiredSkills.forEach(req => {
                if (candidateLowerSet.has(req.toLowerCase())) {
                    matching.push(req);
                } else {
                    missing.push(req);
                }
            });

            const score = (matching.length / requiredSkills.length) * 100;
            const roundedScore = Math.round(score * 10) / 10;

            return {
                score: roundedScore,
                matchingSkills: matching,
                missingSkills: missing,
                isEligible: roundedScore >= 50.0
            };
        },

        detectCreatorSkillGap(creatorSkillsStr, requiredSkillsStr) {
            const creatorSkills = normalizeSkills(creatorSkillsStr);
            const requiredSkills = normalizeSkills(requiredSkillsStr);
            const creatorLowerSet = new Set(creatorSkills.map(s => s.toLowerCase()));

            return requiredSkills.filter(req => !creatorLowerSet.has(req.toLowerCase()));
        },

        computeTeamSkillCoverage(memberStudents, requiredSkillsStr) {
            const requiredSkills = normalizeSkills(requiredSkillsStr);
            const teamSkillsSet = new Set();

            (memberStudents || []).forEach(student => {
                if (student && student.skills) {
                    const sSkills = normalizeSkills(student.skills);
                    sSkills.forEach(skill => teamSkillsSet.add(skill.toLowerCase()));
                }
            });

            const covered = [];
            const remaining = [];

            requiredSkills.forEach(req => {
                if (teamSkillsSet.has(req.toLowerCase())) {
                    covered.push(req);
                } else {
                    remaining.push(req);
                }
            });

            return { covered, remaining };
        }
    };

    // ==========================================
    // 3. JAVA REST API CLIENT (Connecting to MySQL)
    // ==========================================
    const API = {
        async login(emailOrId, password) {
            const res = await fetch('/api/auth/login', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ email: emailOrId, password: password })
            });
            const data = await res.json().catch(() => ({ success: false, message: "Server connection failed" }));
            return { ok: res.ok, status: res.status, ...data };
        },

        async register(data) {
            const res = await fetch('/api/auth/register', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(data)
            });
            const body = await res.json().catch(() => ({ success: false, message: "Server connection failed" }));
            return { ok: res.ok, status: res.status, ...body };
        },

        async resetPassword(email, newPassword) {
            const res = await fetch('/api/auth/reset-password', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ email, newPassword })
            });
            const body = await res.json().catch(() => ({ success: false, message: "Server connection failed" }));
            return { ok: res.ok, status: res.status, ...body };
        },

        async getProfile(studentId) {
            const res = await fetch(`/api/auth/profile?id=${studentId}`);
            if (!res.ok) throw new Error("Failed to load profile");
            return await res.json();
        },

        async updateProfile(profileData) {
            const res = await fetch('/api/auth/profile', {
                method: 'PUT',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(profileData)
            });
            const body = await res.json().catch(() => ({ success: false, message: "Server connection failed" }));
            return { ok: res.ok, status: res.status, ...body };
        },

        async getProjects() {
            const res = await fetch('/api/projects');
            if (!res.ok) throw new Error("Failed to load projects from server");
            return await res.json();
        },

        async createProject(projectData) {
            const res = await fetch('/api/projects', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(projectData)
            });
            const body = await res.json().catch(() => ({ success: false, message: "Server connection failed" }));
            return { ok: res.ok, status: res.status, ...body };
        },

        async getProjectMembers(projectId) {
            const res = await fetch(`/api/projects/members?projectId=${projectId}`);
            if (!res.ok) throw new Error("Failed to load team members");
            return await res.json();
        },

        async getIncomingRequests(creatorId) {
            const res = await fetch(`/api/requests?creatorId=${creatorId}`);
            if (!res.ok) throw new Error("Failed to load incoming requests");
            return await res.json();
        },

        async getOutgoingRequests(studentId) {
            const res = await fetch(`/api/requests?studentId=${studentId}`);
            if (!res.ok) throw new Error("Failed to load outgoing requests");
            return await res.json();
        },

        async submitRequest(projectId, studentId, message) {
            const res = await fetch('/api/requests', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    projectId: String(projectId),
                    studentId: String(studentId),
                    message: message
                })
            });
            const body = await res.json().catch(() => ({ success: false, message: "Server connection failed" }));
            return { ok: res.ok, status: res.status, ...body };
        },

        async updateRequestStatus(requestId, status, creatorId) {
            const res = await fetch('/api/requests', {
                method: 'PUT',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    requestId: String(requestId),
                    status: status,
                    creatorId: String(creatorId)
                })
            });
            const body = await res.json().catch(() => ({ success: false, message: "Server connection failed" }));
            return { ok: res.ok, status: res.status, ...body };
        },

        async getStats(studentId) {
            const res = await fetch(`/api/stats?studentId=${studentId}`);
            if (!res.ok) throw new Error("Failed to load stats");
            return await res.json();
        }
    };

    // ==========================================
    // 4. AUTH & SESSION MANAGER
    // ==========================================
    const Auth = {
        getCurrentUser() {
            try {
                const userJson = sessionStorage.getItem('stf_active_user');
                if (!userJson) return null;
                return JSON.parse(userJson);
            } catch (e) {
                return null;
            }
        },

        setCurrentUser(user) {
            if (user) {
                sessionStorage.setItem('stf_active_user', JSON.stringify(user));
            } else {
                sessionStorage.removeItem('stf_active_user');
            }
        },

        logout() {
            this.setCurrentUser(null);
        }
    };

    // ==========================================
    // 5. UI CONTROLLER & VIEW RENDERER
    // ==========================================
    const UI = {
        // Cached in-memory state loaded from MySQL
        cachedProjects: [],
        cachedOutgoingRequests: [],
        cachedIncomingRequests: [],

        init() {
            this.bindAuthEvents();
            this.bindNavigation();
            this.bindModals();
            this.bindFormEvents();
            this.checkSession();
        },

        showToast(message, type = 'info') {
            const container = document.getElementById('toast-container');
            if (!container) return;

            const toast = document.createElement('div');
            toast.className = `toast toast-${type}`;
            
            const icon = type === 'success' ? '✓' : type === 'danger' ? '✕' : 'ℹ';
            toast.innerHTML = `<span><strong>${icon}</strong> ${message}</span>`;
            
            container.appendChild(toast);

            setTimeout(() => {
                toast.style.animation = 'toastSlideIn 0.3s ease reverse forwards';
                setTimeout(() => toast.remove(), 300);
            }, 3800);
        },

        async checkSession() {
            const user = Auth.getCurrentUser();
            if (user) {
                try {
                    // Refresh student data from MySQL
                    const profileRes = await API.getProfile(user.id);
                    if (profileRes.success && profileRes.user) {
                        Auth.setCurrentUser(profileRes.user);
                        this.showDashboard(profileRes.user);
                        return;
                    }
                } catch (e) {
                    // If network fails, still show cached session
                }
                this.showDashboard(user);
            } else {
                this.showAuth();
            }
        },

        clearAuthForms() {
            const loginForm = document.getElementById('login-form');
            if (loginForm) loginForm.reset();
            const regForm = document.getElementById('register-form');
            if (regForm) regForm.reset();

            const loginEmail = document.getElementById('login-email');
            if (loginEmail) loginEmail.value = '';
            const loginPass = document.getElementById('login-password');
            if (loginPass) {
                loginPass.value = '';
                loginPass.type = 'password';
            }
            const showCheckbox = document.getElementById('login-show-pass');
            if (showCheckbox) showCheckbox.checked = false;
            const toggleBtn = document.getElementById('toggle-login-pass');
            if (toggleBtn) toggleBtn.textContent = '👁️';

            const regSkills = document.getElementById('reg-skills');
            if (regSkills) regSkills.value = '';
            const regChips = document.getElementById('reg-skill-chips');
            if (regChips) regChips.innerHTML = '';
        },

        showAuth() {
            document.getElementById('auth-screen').classList.remove('hidden');
            document.getElementById('dashboard-screen').classList.add('hidden');
            this.clearAuthForms();
            this.toggleAuthCard('login');
        },

        showDashboard(user) {
            document.getElementById('auth-screen').classList.add('hidden');
            document.getElementById('dashboard-screen').classList.remove('hidden');

            this.updateHeader(user);
            this.navigateTo('dashboard');
        },

        async updateHeader(user) {
            if (!user) return;
            const avatar = document.getElementById('header-avatar');
            const name = document.getElementById('header-student-name');
            const dept = document.getElementById('header-student-dept');

            const initials = (user.name || 'Student')
                .split(' ')
                .map(n => n[0])
                .join('')
                .substring(0, 2)
                .toUpperCase();

            avatar.textContent = initials;
            name.textContent = user.name;
            dept.textContent = user.department || "Student";
            
            // Update incoming requests badge count from MySQL
            try {
                const incoming = await API.getIncomingRequests(user.id);
                this.cachedIncomingRequests = incoming;
                const pendingCount = incoming.filter(r => r.status === 'Pending').length;
                const badge = document.getElementById('badge-incoming-count');
                if (pendingCount > 0) {
                    badge.textContent = pendingCount;
                    badge.classList.remove('hidden');
                } else {
                    badge.classList.add('hidden');
                }
            } catch (e) {}
        },

        toggleAuthCard(cardType) {
            const loginCard = document.getElementById('login-card');
            const registerCard = document.getElementById('register-card');
            const loginErr = document.getElementById('login-error');
            const regErr = document.getElementById('register-error');

            loginErr.classList.add('hidden');
            regErr.classList.add('hidden');

            if (cardType === 'register') {
                loginCard.classList.add('hidden');
                registerCard.classList.remove('hidden');
            } else {
                registerCard.classList.add('hidden');
                loginCard.classList.remove('hidden');
            }
        },

        bindAuthEvents() {
            document.getElementById('btn-goto-register').addEventListener('click', () => {
                this.toggleAuthCard('register');
            });
            document.getElementById('btn-goto-login').addEventListener('click', () => {
                this.toggleAuthCard('login');
            });

            // Password eye toggle
            const togglePassBtn = document.getElementById('toggle-login-pass');
            const loginPassInput = document.getElementById('login-password');
            const loginShowCheckbox = document.getElementById('login-show-pass');

            const toggleVisibility = () => {
                const isPass = loginPassInput.type === 'password';
                loginPassInput.type = isPass ? 'text' : 'password';
                loginShowCheckbox.checked = isPass;
                togglePassBtn.textContent = isPass ? '🔒' : '👁️';
            };

            togglePassBtn.addEventListener('click', toggleVisibility);
            loginShowCheckbox.addEventListener('change', () => {
                loginPassInput.type = loginShowCheckbox.checked ? 'text' : 'password';
                togglePassBtn.textContent = loginShowCheckbox.checked ? '🔒' : '👁️';
            });

            // Login form submission
            document.getElementById('login-form').addEventListener('submit', async (e) => {
                e.preventDefault();
                const email = document.getElementById('login-email').value;
                const pass = document.getElementById('login-password').value;
                await this.executeLogin(email, pass);
            });

            // Register form submission
            document.getElementById('register-form').addEventListener('submit', async (e) => {
                e.preventDefault();
                const regSkillsVal = document.getElementById('reg-skills') ? document.getElementById('reg-skills').value : '';
                
                // Front-end skill validation against canonical dictionary
                if (regSkillsVal && regSkillsVal.trim().length > 0) {
                    const validation = validateSkillsInput(regSkillsVal);
                    if (!validation.isValid) {
                        const errBox = document.getElementById('register-error');
                        errBox.textContent = `Unrecognized technical skill(s): "${validation.invalidSkills.join(', ')}". Only recognized technologies are allowed.`;
                        errBox.classList.remove('hidden');
                        return;
                    }
                }

                const regData = {
                    name: document.getElementById('reg-name').value.trim(),
                    email: document.getElementById('reg-email').value.trim(),
                    department: document.getElementById('reg-dept').value,
                    year: document.getElementById('reg-year').value,
                    skills: regSkillsVal,
                    password: document.getElementById('reg-password').value,
                    confirmPassword: document.getElementById('reg-confirm-password').value
                };

                if (regData.password !== regData.confirmPassword) {
                    const errBox = document.getElementById('register-error');
                    errBox.textContent = "Passwords do not match.";
                    errBox.classList.remove('hidden');
                    return;
                }

                const errBox = document.getElementById('register-error');
                try {
                    const res = await API.register(regData);
                    if (res.success) {
                        errBox.classList.add('hidden');
                        this.clearAuthForms();
                        this.showToast(`Account successfully created in database! Please sign in.`, 'success');
                        this.toggleAuthCard('login');
                        document.getElementById('login-email').value = regData.email;
                    } else {
                        errBox.textContent = res.message || "Registration failed.";
                        errBox.classList.remove('hidden');
                    }
                } catch (err) {
                    errBox.textContent = "Could not connect to backend server: " + err.message;
                    errBox.classList.remove('hidden');
                }
            });

            // Live skill chip update on registration skills typing
            const regSkillsInput = document.getElementById('reg-skills');
            if (regSkillsInput) {
                regSkillsInput.addEventListener('input', () => {
                    this.renderFieldSkillChips('reg-skills', 'reg-skill-chips', 'reg-skills-error');
                });
            }

            // Logout button
            document.getElementById('btn-logout').addEventListener('click', () => {
                Auth.logout();
                this.clearAuthForms();
                this.showToast("You have been signed out.", "info");
                this.showAuth();
            });

            // Mobile menu drawer
            const menuToggle = document.getElementById('mobile-menu-toggle');
            const sidebar = document.getElementById('sidebar');
            menuToggle.addEventListener('click', () => {
                sidebar.classList.toggle('open');
            });
        },

        async executeLogin(email, pass) {
            const errBox = document.getElementById('login-error');
            try {
                const res = await API.login(email, pass);
                if (res.success && res.user) {
                    Auth.setCurrentUser(res.user);
                    errBox.classList.add('hidden');
                    this.clearAuthForms();
                    this.showToast(`Welcome back, ${res.user.name}!`, 'success');
                    this.showDashboard(res.user);
                } else {
                    errBox.textContent = res.message || "Invalid credentials. Please verify your email/ID and password.";
                    errBox.classList.remove('hidden');
                }
            } catch (err) {
                errBox.textContent = "Failed to connect to backend server on localhost:8080. Ensure the Java server is running.";
                errBox.classList.remove('hidden');
            }
        },

        bindNavigation() {
            // Sidebar buttons
            document.querySelectorAll('.sidebar-nav .nav-item').forEach(btn => {
                btn.addEventListener('click', () => {
                    const navKey = btn.dataset.nav;
                    if (navKey) this.navigateTo(navKey);
                });
            });

            // Quick actions buttons in dashboard
            document.querySelectorAll('[data-nav]').forEach(el => {
                el.addEventListener('click', (e) => {
                    const navKey = el.dataset.nav;
                    if (navKey) {
                        e.stopPropagation();
                        this.navigateTo(navKey);
                    }
                });
            });

            // Top Header Profile button
            document.getElementById('header-profile-btn').addEventListener('click', () => {
                this.navigateTo('profile');
            });
        },

        async navigateTo(panelKey) {
            // Update active sidebar nav styling
            document.querySelectorAll('.sidebar-nav .nav-item').forEach(btn => {
                if (btn.dataset.nav === panelKey) {
                    btn.classList.add('active');
                } else {
                    btn.classList.remove('active');
                }
            });

            // Hide all panels
            document.querySelectorAll('.content-panel').forEach(panel => {
                panel.classList.add('hidden');
            });

            // Show selected panel
            const targetPanel = document.getElementById(`panel-${panelKey}`);
            if (targetPanel) {
                targetPanel.classList.remove('hidden');
            }

            // Close mobile sidebar if open
            document.getElementById('sidebar').classList.remove('open');

            // Refresh target panel content
            const currentUser = Auth.getCurrentUser();
            if (!currentUser) return;

            switch (panelKey) {
                case 'dashboard':
                    await this.renderDashboardOverview(currentUser);
                    break;
                case 'profile':
                    await this.renderProfilePanel(currentUser);
                    break;
                case 'create-project':
                    document.getElementById('create-project-form').reset();
                    break;
                case 'browse-projects':
                    await this.renderBrowseProjects(currentUser);
                    break;
                case 'my-projects':
                    await this.renderMyProjects(currentUser);
                    break;
                case 'team-requests':
                    await this.renderIncomingRequests(currentUser);
                    break;
                case 'my-requests':
                    await this.renderOutgoingRequests(currentUser);
                    break;
            }
        },

        // ==========================================
        // 6. PANEL RENDERERS
        // ==========================================

        // --- DASHBOARD OVERVIEW ---
        async renderDashboardOverview(user) {
            document.getElementById('overview-welcome-msg').textContent = `Welcome back, ${user.name}!`;

            try {
                // Fetch live stats from MySQL backend
                const stats = await API.getStats(user.id);
                document.getElementById('stat-available-count').textContent = stats.availableProjects ?? 0;
                document.getElementById('stat-my-projects-count').textContent = stats.myProjects ?? 0;
                document.getElementById('stat-pending-count').textContent = stats.pendingRequests ?? 0;
                document.getElementById('stat-accepted-count').textContent = stats.acceptedRequests ?? 0;
            } catch (e) {
                console.warn("Could not load stats from server", e);
            }

            try {
                // Fetch projects and outgoing requests from MySQL
                const [projects, outgoingReqs] = await Promise.all([
                    API.getProjects(),
                    API.getOutgoingRequests(user.id)
                ]);
                this.cachedProjects = projects;
                this.cachedOutgoingRequests = outgoingReqs;

                const recentContainer = document.getElementById('overview-recent-list');
                recentContainer.innerHTML = '';

                const recentProjects = [...projects].slice(0, 3);
                if (recentProjects.length === 0) {
                    recentContainer.innerHTML = `<div class="empty-state"><p>No project activity yet in database.</p></div>`;
                    return;
                }

                recentProjects.forEach(proj => {
                    const match = SkillMatcher.calculateMatch(user.skills, proj.requiredSkills);
                    const userReq = outgoingReqs.find(r => Number(r.projectId) === Number(proj.id));
                    const isCreator = Number(proj.creatorId) === Number(user.id);
                    const isMember = (proj.members && proj.members.map(Number).includes(Number(user.id))) || (userReq && userReq.status === 'Accepted');
                    const isFull = proj.status === 'Team Formed' || (proj.members && proj.members.length >= proj.teamSize);

                    const item = document.createElement('div');
                    item.className = 'recent-item';
                    item.innerHTML = `
                        <div class="recent-item-info">
                            <div class="recent-title">${this.escapeHtml(proj.title)}</div>
                            <div class="recent-meta">
                                <span>🏛️ ${this.escapeHtml(proj.domain)}</span>
                                <span>👤 By ${this.escapeHtml(proj.creatorName || "Project Lead")}</span>
                                <span>👥 ${proj.members ? proj.members.length : 1}/${proj.teamSize} Members</span>
                                ${isFull ? `<span class="badge-mini-formed" style="background:#F3E8FF;color:#6B21A8;border:1px solid #D8B4FE;padding:2px 8px;border-radius:12px;font-size:11px;font-weight:700;">Team Formed</span>` : ''}
                            </div>
                        </div>
                        <div class="recent-item-action">
                            <span class="match-score-pill ${match.score >= 50 ? 'eligible' : 'low'}">
                                ${match.score}% Match
                            </span>
                            ${isCreator ? `
                                <button type="button" class="btn btn-secondary btn-sm" data-nav="my-projects">Your Project</button>
                            ` : isMember ? `
                                <button type="button" class="btn btn-success btn-sm" disabled style="opacity:0.95; cursor:default;">✓ Joined Team</button>
                            ` : userReq && userReq.status === 'Pending' ? `
                                <button type="button" class="btn btn-secondary btn-sm" data-nav="my-requests">Applied (Pending)</button>
                            ` : userReq && userReq.status === 'Rejected' ? `
                                <button type="button" class="btn btn-rejected btn-sm" data-nav="my-requests">Application Rejected</button>
                            ` : isFull ? `
                                <button type="button" class="btn btn-secondary btn-sm" disabled>Team Full</button>
                            ` : !match.isEligible ? `
                                <button type="button" class="btn btn-secondary btn-sm" disabled title="Requires minimum 50% skill match" style="opacity:0.65; cursor:not-allowed;">Ineligible (&lt;50%)</button>
                            ` : `
                                <button type="button" class="btn btn-primary btn-sm btn-quick-join" data-id="${proj.id}">Join</button>
                            `}
                        </div>
                    `;
                    recentContainer.appendChild(item);
                });

                recentContainer.querySelectorAll('.btn-quick-join').forEach(btn => {
                    btn.addEventListener('click', (e) => {
                        e.stopPropagation();
                        this.openJoinModal(btn.dataset.id, user);
                    });
                });

                recentContainer.querySelectorAll('[data-nav]').forEach(btn => {
                    btn.addEventListener('click', () => this.navigateTo(btn.dataset.nav));
                });
            } catch (err) {
                console.warn("Could not load recent projects", err);
            }
        },

        // --- MY PROFILE ---
        async renderProfilePanel(user) {
            try {
                const fresh = await API.getProfile(user.id);
                if (fresh.success && fresh.user) {
                    user = fresh.user;
                    Auth.setCurrentUser(user);
                }
            } catch (e) {}

            const initials = (user.name || 'Student').split(' ').map(n => n[0]).join('').substring(0, 2).toUpperCase();
            document.getElementById('profile-big-avatar').textContent = initials;
            document.getElementById('profile-display-name').textContent = user.name;
            document.getElementById('profile-display-sub').textContent = `${user.department} • ${user.year}`;

            document.getElementById('prof-name').value = user.name;
            document.getElementById('prof-email').value = user.email;
            document.getElementById('prof-dept').value = user.department;
            document.getElementById('prof-year').value = user.year;
            document.getElementById('prof-skills').value = user.skills || '';
            document.getElementById('prof-intro').value = user.intro || '';

            this.renderSkillChips(user.skills);
        },

        renderSkillChips(skillsStr) {
            return this.renderFieldSkillChips('prof-skills', 'prof-skill-chips', 'prof-skills-error');
        },

        renderFieldSkillChips(inputId, chipsContainerId, errorContainerId) {
            const inputField = document.getElementById(inputId);
            const container = document.getElementById(chipsContainerId);
            const errorContainer = document.getElementById(errorContainerId);
            if (!inputField || !container) return { isValid: true, validSkills: [], invalidSkills: [] };

            const skillsStr = inputField.value;
            container.innerHTML = '';
            const validation = validateSkillsInput(skillsStr);

            validation.validSkills.forEach(skill => {
                const chip = document.createElement('span');
                chip.className = 'chip chip-valid';
                chip.innerHTML = `<span style="color:#059669;margin-right:4px;">✓</span>${skill}`;
                container.appendChild(chip);
            });

            validation.invalidSkills.forEach(skill => {
                const chip = document.createElement('span');
                chip.className = 'chip chip-invalid';
                chip.innerHTML = `<span style="color:#DC2626;margin-right:4px;">✕</span>${skill} <small style="opacity:0.85;margin-left:4px;font-size:10px;">(Invalid Skill)</small>`;
                container.appendChild(chip);
            });

            if (!validation.isValid && validation.invalidSkills.length > 0) {
                inputField.classList.add('input-invalid');
                if (errorContainer) {
                    errorContainer.innerHTML = `⚠️ <strong>Unknown technical skill${validation.invalidSkills.length > 1 ? 's' : ''}:</strong> "${validation.invalidSkills.join(', ')}". Only recognized technologies (e.g. Java, Python, HTML, CSS, React, MySQL) are allowed.`;
                    errorContainer.classList.remove('hidden');
                }
            } else {
                inputField.classList.remove('input-invalid');
                if (errorContainer) {
                    errorContainer.innerHTML = '';
                    errorContainer.classList.add('hidden');
                }
            }

            return validation;
        },

        // --- BROWSE PROJECTS ---
        async renderBrowseProjects(user) {
            const searchVal = (document.getElementById('browse-search').value || '').toLowerCase().trim();
            const domainVal = document.getElementById('browse-domain-filter').value;
            const matchFilter = document.getElementById('browse-match-filter').value;
            const grid = document.getElementById('browse-projects-grid');
            grid.innerHTML = '<div class="empty-state" style="grid-column: 1 / -1;"><p>Loading projects from MySQL database...</p></div>';

            try {
                const [allProjects, outgoingReqs] = await Promise.all([
                    API.getProjects(),
                    API.getOutgoingRequests(user.id)
                ]);
                this.cachedProjects = allProjects;
                this.cachedOutgoingRequests = outgoingReqs;

                grid.innerHTML = '';

                let filtered = allProjects.filter(proj => {
                    if (domainVal !== 'All' && proj.domain !== domainVal) return false;

                    if (searchVal) {
                        const pTitle = (proj.title || '').toLowerCase();
                        const pDomain = (proj.domain || '').toLowerCase();
                        const pDesc = (proj.description || '').toLowerCase();
                        const pSkillsStr = (proj.requiredSkills || '').toLowerCase();
                        const pSkillsList = pSkillsStr.split(',').map(s => s.trim()).filter(Boolean);

                        const directMatch = pTitle.includes(searchVal) || 
                                            pDomain.includes(searchVal) || 
                                            pDesc.includes(searchVal) || 
                                            pSkillsStr.includes(searchVal);

                        if (!directMatch) {
                            let tokens = searchVal.includes(',')
                                ? searchVal.split(',').map(t => t.trim()).filter(Boolean)
                                : searchVal.split(/\s+/).map(t => t.trim()).filter(Boolean);

                            const allTokensMatch = tokens.length > 0 && tokens.every(token => {
                                const matchSkill = pSkillsList.some(s => s.includes(token));
                                const matchOther = pTitle.includes(token) || pDomain.includes(token) || pDesc.includes(token);
                                return matchSkill || matchOther;
                            });

                            if (!allTokensMatch) return false;
                        }
                    }

                    const matchResult = SkillMatcher.calculateMatch(user.skills, proj.requiredSkills);
                    if (matchFilter === 'eligible' && !matchResult.isEligible) return false;
                    if (matchFilter === 'high' && matchResult.score < 75.0) return false;
                    if (matchFilter === 'full' && matchResult.score < 100.0) return false;

                    return true;
                });

                if (filtered.length === 0) {
                    grid.innerHTML = `
                        <div class="empty-state" style="grid-column: 1 / -1;">
                            <div class="empty-icon">🔍</div>
                            <div class="empty-title">No Matching Projects Found</div>
                            <p class="empty-text">Try adjusting your search criteria or resetting filters.</p>
                        </div>
                    `;
                    return;
                }

                filtered.forEach(proj => {
                    const match = SkillMatcher.calculateMatch(user.skills, proj.requiredSkills);
                    const creatorGaps = SkillMatcher.detectCreatorSkillGap(proj.creatorSkills || "", proj.requiredSkills);
                    const userReq = outgoingReqs.find(r => Number(r.projectId) === Number(proj.id));
                    const isCreator = Number(proj.creatorId) === Number(user.id);
                    const isMember = (proj.members && proj.members.map(Number).includes(Number(user.id))) || (userReq && userReq.status === 'Accepted');
                    const isFull = proj.status === 'Team Formed' || (proj.members && proj.members.length >= proj.teamSize);

                    const card = document.createElement('div');
                    card.className = 'project-card';
                    card.innerHTML = `
                        <div class="project-header">
                            <span class="project-domain-tag">${this.escapeHtml(proj.domain)}</span>
                            <span class="status-badge ${proj.status === 'Team Formed' ? 'status-formed' : 'status-recruiting'}">
                                ${proj.status}
                            </span>
                        </div>

                        <h3 class="project-title">${this.escapeHtml(proj.title)}</h3>
                        <p class="project-desc">${this.escapeHtml(proj.description)}</p>

                        <div class="match-banner">
                            <div class="match-score-badge ${match.score >= 50 ? 'match-high' : 'match-low'}">
                                ${match.score}%
                            </div>
                            <div class="match-info">
                                <span class="match-label">${match.score >= 50 ? 'Eligible for Joining' : 'Skill Match Low (<50%)'}</span>
                                <span class="match-sub">${match.matchingSkills.length} of ${normalizeSkills(proj.requiredSkills).length} required skills matched</span>
                            </div>
                        </div>

                        <div class="project-skills-list">
                            ${normalizeSkills(proj.requiredSkills).map(s => {
                                const isMatch = match.matchingSkills.includes(s);
                                return `<span class="chip ${isMatch ? 'chip-match' : ''}">${isMatch ? '✓ ' : ''}${this.escapeHtml(s)}</span>`;
                            }).join('')}
                        </div>

                        ${creatorGaps.length > 0 ? `
                            <div class="gap-alert-box">
                                <strong>💡 Creator Skill Gap:</strong> Project creator seeks collaborators skilled in: 
                                <em>${creatorGaps.join(', ')}</em>
                            </div>
                        ` : ''}

                        <div class="project-meta-row">
                            <span>👤 Creator: <strong>${this.escapeHtml(proj.creatorName || "Project Lead")}</strong></span>
                            <span>👥 Team: <strong>${proj.members ? proj.members.length : 1} / ${proj.teamSize}</strong></span>
                        </div>

                        <div class="project-footer">
                            <button type="button" class="btn btn-secondary btn-sm btn-view-team" data-id="${proj.id}">
                                View Team (${proj.members ? proj.members.length : 1})
                            </button>
                            
                            ${isCreator ? `
                                <button type="button" class="btn btn-secondary btn-sm" disabled>Your Project</button>
                            ` : isMember ? `
                                <button type="button" class="btn btn-success btn-sm" disabled style="opacity:0.95; cursor:default;">✓ Joined Team</button>
                            ` : userReq && userReq.status === 'Pending' ? `
                                <button type="button" class="btn btn-secondary btn-sm" disabled>Application Sent (Pending)</button>
                            ` : userReq && userReq.status === 'Rejected' ? `
                                <button type="button" class="btn btn-rejected btn-sm" disabled>Application Rejected</button>
                            ` : isFull ? `
                                <button type="button" class="btn btn-secondary btn-sm" disabled>Team Full</button>
                            ` : !match.isEligible ? `
                                <button type="button" class="btn btn-secondary btn-sm" disabled title="Requires at least 50% skill match">Ineligible (&lt;50%)</button>
                            ` : `
                                <button type="button" class="btn btn-primary btn-sm btn-apply-join" data-id="${proj.id}">
                                    Request to Join
                                </button>
                            `}
                        </div>
                    `;

                    grid.appendChild(card);
                });

                grid.querySelectorAll('.btn-apply-join').forEach(btn => {
                    btn.addEventListener('click', () => {
                        this.openJoinModal(btn.dataset.id, user);
                    });
                });

                grid.querySelectorAll('.btn-view-team').forEach(btn => {
                    btn.addEventListener('click', () => {
                        this.openTeamModal(btn.dataset.id);
                    });
                });
            } catch (err) {
                grid.innerHTML = `
                    <div class="empty-state" style="grid-column: 1 / -1;">
                        <div class="empty-title">Error Loading Projects</div>
                        <p class="empty-text">${this.escapeHtml(err.message)}</p>
                    </div>
                `;
            }
        },

        // --- MY PROJECTS ---
        async renderMyProjects(user) {
            const container = document.getElementById('my-projects-list');
            const headerBtn = document.getElementById('btn-myproj-create');
            container.innerHTML = '<div class="empty-state"><p>Loading your projects from database...</p></div>';

            if (headerBtn) headerBtn.classList.remove('hidden');

            try {
                const [allProjects, incomingReqs] = await Promise.all([
                    API.getProjects(),
                    API.getIncomingRequests(user.id)
                ]);
                this.cachedProjects = allProjects;
                this.cachedIncomingRequests = incomingReqs;

                const myCreatedProjects = allProjects.filter(p => Number(p.creatorId) === Number(user.id));
                const myJoinedProjects = allProjects.filter(p => Number(p.creatorId) !== Number(user.id) && p.members && p.members.map(Number).includes(Number(user.id)));

                container.innerHTML = '';

                if (myCreatedProjects.length === 0 && myJoinedProjects.length === 0) {
                    if (headerBtn) headerBtn.classList.add('hidden');
                    container.innerHTML = `
                        <div class="empty-state">
                            <div class="empty-icon">📁</div>
                            <div class="empty-title">No Projects Yet</div>
                            <p class="empty-text">Create your first college project or browse open campus projects to join a team.</p>
                            <button type="button" class="btn btn-primary" data-nav="create-project" style="margin-top: 1rem;">+ Create Project</button>
                        </div>
                    `;
                    container.querySelectorAll('[data-nav]').forEach(b => b.addEventListener('click', () => this.navigateTo(b.dataset.nav)));
                    return;
                }

                // 1. Projects Created by User
                if (myCreatedProjects.length > 0) {
                    const createdHeading = document.createElement('h3');
                    createdHeading.style.cssText = 'margin: 10px 0 16px; color: var(--text-dark); font-size: 16px; font-weight: 700;';
                    createdHeading.textContent = `Projects Created by You (${myCreatedProjects.length})`;
                    container.appendChild(createdHeading);

                    myCreatedProjects.forEach(proj => {
                        const incomingForProj = incomingReqs.filter(r => Number(r.projectId) === Number(proj.id) && r.status === 'Pending');
                        const coveredList = proj.coveredSkills ? proj.coveredSkills.split(',').map(s => s.trim()).filter(Boolean) : [];
                        const remainingList = proj.missingSkills ? proj.missingSkills.split(',').map(s => s.trim()).filter(Boolean) : [];

                        const card = document.createElement('div');
                        card.className = 'card my-project-card';
                        card.innerHTML = `
                            <div class="my-proj-header">
                                <div>
                                    <span class="project-domain-tag">${this.escapeHtml(proj.domain)}</span>
                                    <h2 class="my-proj-title">${this.escapeHtml(proj.title)}</h2>
                                </div>
                                <span class="status-badge ${proj.status === 'Team Formed' ? 'status-formed' : 'status-recruiting'}">
                                    ${proj.status}
                                </span>
                            </div>

                            <p class="project-desc">${this.escapeHtml(proj.description)}</p>

                            <div class="coverage-block">
                                <h4 class="coverage-title">Team Skills Coverage:</h4>
                                <div class="coverage-chips">
                                    ${coveredList.map(s => `<span class="chip chip-covered">✓ ${this.escapeHtml(s)}</span>`).join('')}
                                    ${remainingList.map(s => `<span class="chip chip-remaining">⏳ Needed: ${this.escapeHtml(s)}</span>`).join('')}
                                </div>
                            </div>

                            <div class="my-proj-footer">
                                <div class="my-proj-meta">
                                    <span>👥 Team Members: <strong>${proj.members ? proj.members.length : 1} of ${proj.teamSize}</strong></span>
                                    <span>📅 Created: ${proj.createdAt || "Active"}</span>
                                    ${incomingForProj.length > 0 ? `<span class="badge-pending-req">🔔 ${incomingForProj.length} Pending Application(s)</span>` : ''}
                                </div>
                                <div class="my-proj-buttons">
                                    <button type="button" class="btn btn-secondary btn-sm btn-view-my-team" data-id="${proj.id}">Team Roster (${proj.members ? proj.members.length : 1})</button>
                                    <button type="button" class="btn btn-primary btn-sm btn-manage-reqs" data-nav="team-requests">Manage Requests</button>
                                </div>
                            </div>
                        `;
                        container.appendChild(card);
                    });
                }

                // 2. Teams Joined by User (Approved Member)
                if (myJoinedProjects.length > 0) {
                    const joinedHeading = document.createElement('h3');
                    joinedHeading.style.cssText = 'margin: 28px 0 16px; color: var(--text-dark); font-size: 16px; font-weight: 700; display: flex; align-items: center; gap: 8px;';
                    joinedHeading.innerHTML = `<span>Teams You Have Joined</span> <span style="background:#ECFDF5;color:#059669;padding:2px 8px;border-radius:12px;font-size:12px;font-weight:700;">${myJoinedProjects.length} Approved</span>`;
                    container.appendChild(joinedHeading);

                    myJoinedProjects.forEach(proj => {
                        const coveredList = proj.coveredSkills ? proj.coveredSkills.split(',').map(s => s.trim()).filter(Boolean) : [];
                        const remainingList = proj.missingSkills ? proj.missingSkills.split(',').map(s => s.trim()).filter(Boolean) : [];

                        const card = document.createElement('div');
                        card.className = 'card my-project-card';
                        card.style.borderLeft = '4px solid #059669';
                        card.innerHTML = `
                            <div class="my-proj-header">
                                <div>
                                    <div style="display:flex;gap:8px;align-items:center;margin-bottom:6px;">
                                        <span class="project-domain-tag">${this.escapeHtml(proj.domain)}</span>
                                        <span class="chip chip-valid" style="font-size:11px;padding:2px 8px;background:#ECFDF5;color:#059669;font-weight:700;">✓ Accepted Team Member</span>
                                    </div>
                                    <h2 class="my-proj-title">${this.escapeHtml(proj.title)}</h2>
                                </div>
                                <span class="status-badge ${proj.status === 'Team Formed' ? 'status-formed' : 'status-recruiting'}">
                                    ${proj.status}
                                </span>
                            </div>

                            <p class="project-desc">${this.escapeHtml(proj.description)}</p>

                            <div class="coverage-block">
                                <h4 class="coverage-title">Team Skills Coverage:</h4>
                                <div class="coverage-chips">
                                    ${coveredList.map(s => `<span class="chip chip-covered">✓ ${this.escapeHtml(s)}</span>`).join('')}
                                    ${remainingList.map(s => `<span class="chip chip-remaining">⏳ Needed: ${this.escapeHtml(s)}</span>`).join('')}
                                </div>
                            </div>

                            <div class="my-proj-footer">
                                <div class="my-proj-meta">
                                    <span>👑 Creator: <strong>${this.escapeHtml(proj.creatorName || "Project Lead")}</strong></span>
                                    <span>👥 Team Members: <strong>${proj.members ? proj.members.length : 1} of ${proj.teamSize}</strong></span>
                                </div>
                                <div class="my-proj-buttons">
                                    <button type="button" class="btn btn-secondary btn-sm btn-view-my-team" data-id="${proj.id}">Team Roster (${proj.members ? proj.members.length : 1})</button>
                                </div>
                            </div>
                        `;
                        container.appendChild(card);
                    });
                }

                container.querySelectorAll('.btn-view-my-team').forEach(btn => {
                    btn.addEventListener('click', () => this.openTeamModal(btn.dataset.id));
                });

                container.querySelectorAll('.btn-manage-reqs').forEach(btn => {
                    btn.addEventListener('click', () => this.navigateTo('team-requests'));
                });
            } catch (err) {
                container.innerHTML = `<div class="empty-state"><p>Error loading projects: ${this.escapeHtml(err.message)}</p></div>`;
            }
        },

        // --- TEAM REQUESTS (Creator Review Table) ---
        async renderIncomingRequests(user) {
            const tbody = document.getElementById('incoming-requests-tbody');
            tbody.innerHTML = '<tr><td colspan="7" class="empty-cell">Loading incoming requests from MySQL...</td></tr>';

            try {
                const incoming = await API.getIncomingRequests(user.id);
                this.cachedIncomingRequests = incoming;
                tbody.innerHTML = '';

                if (incoming.length === 0) {
                    tbody.innerHTML = `
                        <tr>
                            <td colspan="7" class="empty-cell">
                                <div class="empty-state">
                                    <div class="empty-title">No Incoming Team Requests</div>
                                    <p class="empty-text">When students apply to your created projects, their requests will appear here for your review.</p>
                                </div>
                            </td>
                        </tr>
                    `;
                    return;
                }

                incoming.forEach(req => {
                    const tr = document.createElement('tr');
                    tr.innerHTML = `
                        <td><strong>#${req.id}</strong></td>
                        <td><strong>${this.escapeHtml(req.projectTitle)}</strong></td>
                        <td>${this.escapeHtml(req.studentName)}</td>
                        <td>
                            <span class="match-score-pill ${req.matchScore >= 50 ? 'eligible' : 'low'}">
                                ${req.matchScore}%
                            </span>
                        </td>
                        <td><div class="cell-skills">${this.escapeHtml(req.studentSkills || '-')}</div></td>
                        <td>
                            <span class="status-pill status-${req.status.toLowerCase()}">${req.status}</span>
                        </td>
                        <td>
                            <button type="button" class="btn btn-secondary btn-sm btn-review-req" data-id="${req.id}">
                                Review Request
                            </button>
                        </td>
                    `;
                    tbody.appendChild(tr);
                });

                tbody.querySelectorAll('.btn-review-req').forEach(btn => {
                    btn.addEventListener('click', () => this.openReviewModal(btn.dataset.id));
                });
            } catch (err) {
                tbody.innerHTML = `<tr><td colspan="7" class="empty-cell">Error: ${this.escapeHtml(err.message)}</td></tr>`;
            }
        },

        // --- MY REQUESTS (Applicant Outgoing Table) ---
        async renderOutgoingRequests(user) {
            const tbody = document.getElementById('my-requests-tbody');
            tbody.innerHTML = '<tr><td colspan="5" class="empty-cell">Loading your applications from MySQL...</td></tr>';

            try {
                const outgoing = await API.getOutgoingRequests(user.id);
                this.cachedOutgoingRequests = outgoing;
                tbody.innerHTML = '';

                if (outgoing.length === 0) {
                    tbody.innerHTML = `
                        <tr>
                            <td colspan="5" class="empty-cell">
                                <div class="empty-state">
                                    <div class="empty-title">No Applications Submitted</div>
                                    <p class="empty-text">Browse open projects and submit your application to join qualified teams.</p>
                                </div>
                            </td>
                        </tr>
                    `;
                    return;
                }

                outgoing.forEach(req => {
                    const tr = document.createElement('tr');
                    tr.innerHTML = `
                        <td><strong>${this.escapeHtml(req.projectTitle)}</strong></td>
                        <td>${this.escapeHtml(req.projectCreatorName || "Project Lead")}</td>
                        <td>${req.createdAt || "-"}</td>
                        <td>
                            <span class="match-score-pill ${req.matchScore >= 50 ? 'eligible' : 'low'}">
                                ${req.matchScore}%
                            </span>
                        </td>
                        <td>
                            <span class="status-pill status-${req.status.toLowerCase()}">${req.status}</span>
                        </td>
                    `;
                    tbody.appendChild(tr);
                });
            } catch (err) {
                tbody.innerHTML = `<tr><td colspan="5" class="empty-cell">Error: ${this.escapeHtml(err.message)}</td></tr>`;
            }
        },

        // ==========================================
        // 7. FORM BINDINGS & SUBMISSIONS
        // ==========================================
        bindFormEvents() {
            // Profile Form Submit
            document.getElementById('profile-form').addEventListener('submit', async (e) => {
                e.preventDefault();
                const user = Auth.getCurrentUser();
                if (!user) return;

                const rawSkills = document.getElementById('prof-skills').value.trim();
                const validation = validateSkillsInput(rawSkills);

                if (!validation.isValid) {
                    this.showToast(`Cannot save profile: Unrecognized technical skill(s): "${validation.invalidSkills.join(', ')}". Only recognized technologies from the dictionary are allowed.`, "danger");
                    const input = document.getElementById('prof-skills');
                    input.focus();
                    input.classList.add('input-invalid');
                    this.renderFieldSkillChips('prof-skills', 'prof-skill-chips', 'prof-skills-error');
                    return;
                }

                if (validation.validSkills.length === 0) {
                    this.showToast("Please enter at least one valid technical skill.", "danger");
                    const input = document.getElementById('prof-skills');
                    input.focus();
                    return;
                }

                const updatedData = {
                    id: String(user.id),
                    name: document.getElementById('prof-name').value.trim(),
                    email: document.getElementById('prof-email').value.trim(),
                    department: document.getElementById('prof-dept').value,
                    year: document.getElementById('prof-year').value,
                    skills: validation.canonicalSkillsStr,
                    intro: document.getElementById('prof-intro').value.trim()
                };

                try {
                    const res = await API.updateProfile(updatedData);
                    if (res.success && res.user) {
                        Auth.setCurrentUser(res.user);
                        this.updateHeader(res.user);
                        document.getElementById('prof-skills').value = validation.canonicalSkillsStr;
                        this.renderSkillChips(res.user.skills);
                        this.showToast("Your profile and technical skills have been saved to MySQL!", "success");
                    } else {
                        this.showToast(res.message || "Failed to update profile", "danger");
                    }
                } catch (err) {
                    this.showToast("Server error: " + err.message, "danger");
                }
            });

            document.getElementById('prof-skills').addEventListener('input', () => {
                this.renderFieldSkillChips('prof-skills', 'prof-skill-chips', 'prof-skills-error');
            });

            const projSkillsInput = document.getElementById('proj-skills');
            if (projSkillsInput) {
                projSkillsInput.addEventListener('input', () => {
                    this.renderFieldSkillChips('proj-skills', 'proj-skill-chips', 'proj-skills-error');
                });
            }

            // Create Project Form Submit
            document.getElementById('create-project-form').addEventListener('submit', async (e) => {
                e.preventDefault();
                const user = Auth.getCurrentUser();
                if (!user) return;

                const rawSkills = document.getElementById('proj-skills').value.trim();
                const validation = validateSkillsInput(rawSkills);

                if (!validation.isValid) {
                    this.showToast(`Cannot publish project: Unrecognized technical skill(s): "${validation.invalidSkills.join(', ')}". Only recognized technologies from the dictionary are allowed.`, "danger");
                    const input = document.getElementById('proj-skills');
                    input.focus();
                    input.classList.add('input-invalid');
                    this.renderFieldSkillChips('proj-skills', 'proj-skill-chips', 'proj-skills-error');
                    return;
                }

                if (validation.validSkills.length === 0) {
                    this.showToast("Please specify at least one valid technical skill required for this project.", "danger");
                    const input = document.getElementById('proj-skills');
                    input.focus();
                    return;
                }

                const projData = {
                    creatorId: String(user.id),
                    title: document.getElementById('proj-title').value.trim(),
                    domain: document.getElementById('proj-domain').value,
                    teamSize: String(document.getElementById('proj-teamsize').value),
                    requiredSkills: validation.canonicalSkillsStr,
                    description: document.getElementById('proj-desc').value.trim()
                };

                try {
                    const res = await API.createProject(projData);
                    if (res.success) {
                        this.showToast(`Project "${projData.title}" created in MySQL database! Recruiting is now open.`, "success");
                        this.navigateTo('my-projects');
                    } else {
                        this.showToast(res.message || "Failed to create project", "danger");
                    }
                } catch (err) {
                    this.showToast("Server error: " + err.message, "danger");
                }
            });

            // Browse Filters Events
            const applyBrowseFilters = () => {
                const user = Auth.getCurrentUser();
                if (user) this.renderBrowseProjects(user);
            };

            document.getElementById('browse-search').addEventListener('input', applyBrowseFilters);
            document.getElementById('browse-domain-filter').addEventListener('change', applyBrowseFilters);
            document.getElementById('browse-match-filter').addEventListener('change', applyBrowseFilters);
            document.getElementById('browse-reset-filters').addEventListener('click', () => {
                document.getElementById('browse-search').value = '';
                document.getElementById('browse-domain-filter').value = 'All';
                document.getElementById('browse-match-filter').value = 'all';
                applyBrowseFilters();
            });

            // Refresh table buttons
            document.getElementById('refresh-incoming-requests').addEventListener('click', () => {
                const user = Auth.getCurrentUser();
                if (user) {
                    this.renderIncomingRequests(user);
                    this.showToast("Incoming requests refreshed from MySQL.", "info");
                }
            });

            document.getElementById('refresh-my-requests').addEventListener('click', () => {
                const user = Auth.getCurrentUser();
                if (user) {
                    this.renderOutgoingRequests(user);
                    this.showToast("My applications refreshed from MySQL.", "info");
                }
            });
        },

        // ==========================================
        // 8. MODAL HANDLERS
        // ==========================================
        bindModals() {
            document.querySelectorAll('[data-close-modal]').forEach(btn => {
                btn.addEventListener('click', () => {
                    const modalId = btn.dataset.closeModal;
                    this.closeModal(modalId);
                });
            });

            document.querySelectorAll('.modal-overlay').forEach(overlay => {
                overlay.addEventListener('click', (e) => {
                    if (e.target === overlay) {
                        overlay.classList.add('hidden');
                    }
                });
            });

            // Join Request Form Submit
            document.getElementById('form-join-request').addEventListener('submit', async (e) => {
                e.preventDefault();
                const user = Auth.getCurrentUser();
                if (!user) return;

                const projId = document.getElementById('modal-join-proj-id').value;
                const msg = document.getElementById('modal-join-msg').value;

                try {
                    const res = await API.submitRequest(projId, user.id, msg);
                    if (res.success) {
                        this.closeModal('modal-join-request');
                        this.showToast("Join application submitted to MySQL!", "success");
                        await this.renderBrowseProjects(user);
                    } else {
                        this.showToast(res.message || "Failed to submit request", "danger");
                    }
                } catch (err) {
                    this.showToast("Server error: " + err.message, "danger");
                }
            });
        },

        openModal(modalId) {
            const modal = document.getElementById(modalId);
            if (modal) modal.classList.remove('hidden');
        },

        closeModal(modalId) {
            const modal = document.getElementById(modalId);
            if (modal) modal.classList.add('hidden');
        },

        openJoinModal(projectId, user) {
            const project = this.cachedProjects.find(p => Number(p.id) === Number(projectId));
            if (!project) return;

            const match = SkillMatcher.calculateMatch(user.skills, project.requiredSkills);
            if (!match.isEligible) {
                this.showToast(`You are not eligible to join "${project.title}" (${match.score}% match). A minimum 50% skill match is required.`, "danger");
                return;
            }

            document.getElementById('modal-join-title').textContent = `Join "${project.title}"`;
            document.getElementById('modal-join-score').textContent = `Skill Match Score: ${match.score}% (${match.matchingSkills.length}/${normalizeSkills(project.requiredSkills).length} skills)`;
            document.getElementById('modal-join-proj-id').value = project.id;
            document.getElementById('modal-join-msg').value = "I would love to join your project team!";

            this.openModal('modal-join-request');
        },

        // Creator Review Request Modal
        openReviewModal(requestId) {
            const request = this.cachedIncomingRequests.find(r => Number(r.id) === Number(requestId));
            if (!request) return;

            const project = this.cachedProjects.find(p => Number(p.id) === Number(request.projectId)) || { title: request.projectTitle, requiredSkills: request.projectRequiredSkills };
            const match = SkillMatcher.calculateMatch(request.studentSkills, project.requiredSkills || request.projectRequiredSkills);

            document.getElementById('modal-review-project-name').textContent = `Project: ${project.title || request.projectTitle}`;
            
            const deptYear = (request.studentDepartment || request.studentYear)
                ? ` (${request.studentDepartment}${request.studentYear ? ', ' + request.studentYear : ''})`
                : '';
            document.getElementById('review-applicant-name').textContent = `${request.studentName}${deptYear}`;
            
            const statusPill = document.getElementById('review-status-pill');
            statusPill.innerHTML = `<span class="status-pill status-${request.status.toLowerCase()}">${request.status}</span>`;

            document.getElementById('review-match-badge').innerHTML = `
                <span class="match-score-pill ${match.score >= 50 ? 'eligible' : 'low'}">
                    ${match.score}% ${match.isEligible ? '(Eligible)' : '(Below Threshold)'}
                </span>
            `;

            document.getElementById('review-required-skills').textContent = project.requiredSkills || request.projectRequiredSkills || 'None specified';
            document.getElementById('review-applicant-skills').textContent = request.studentSkills || 'None listed';
            document.getElementById('review-matching-skills').textContent = match.matchingSkills.length > 0 ? match.matchingSkills.join(', ') : 'None';
            document.getElementById('review-missing-skills').textContent = match.missingSkills.length > 0 ? match.missingSkills.join(', ') : 'None (100% matched)';
            document.getElementById('review-message-box').textContent = request.message || 'No additional note provided.';

            const actionsContainer = document.getElementById('review-modal-actions');
            actionsContainer.innerHTML = '';

            if (request.status === 'Pending') {
                const acceptBtn = document.createElement('button');
                acceptBtn.type = 'button';
                acceptBtn.className = 'btn btn-success';
                acceptBtn.textContent = '✓ Accept Application';
                acceptBtn.addEventListener('click', async () => {
                    const curUser = Auth.getCurrentUser();
                    try {
                        const res = await API.updateRequestStatus(request.id, 'Accepted', curUser.id);
                        if (res.success) {
                            this.closeModal('modal-review-request');
                            this.showToast(`Accepted ${request.studentName} into your team!`, 'success');
                            await this.renderIncomingRequests(curUser);
                            await this.updateHeader(curUser);
                        } else {
                            this.showToast(res.message || "Failed to accept request", 'danger');
                        }
                    } catch (err) {
                        this.showToast("Server error: " + err.message, 'danger');
                    }
                });

                const rejectBtn = document.createElement('button');
                rejectBtn.type = 'button';
                rejectBtn.className = 'btn btn-danger';
                rejectBtn.textContent = '✕ Reject Application';
                rejectBtn.addEventListener('click', async () => {
                    const curUser = Auth.getCurrentUser();
                    try {
                        const res = await API.updateRequestStatus(request.id, 'Rejected', curUser.id);
                        if (res.success) {
                            this.closeModal('modal-review-request');
                            this.showToast(`Rejected request from ${request.studentName}.`, 'info');
                            await this.renderIncomingRequests(curUser);
                            await this.updateHeader(curUser);
                        } else {
                            this.showToast(res.message || "Failed to reject request", 'danger');
                        }
                    } catch (err) {
                        this.showToast("Server error: " + err.message, 'danger');
                    }
                });

                actionsContainer.appendChild(rejectBtn);
                actionsContainer.appendChild(acceptBtn);
            } else {
                const closeBtn = document.createElement('button');
                closeBtn.type = 'button';
                closeBtn.className = 'btn btn-secondary';
                closeBtn.textContent = 'Close';
                closeBtn.addEventListener('click', () => this.closeModal('modal-review-request'));
                actionsContainer.appendChild(closeBtn);
            }

            this.openModal('modal-review-request');
        },

        // Team Roster Modal
        async openTeamModal(projectId) {
            const project = this.cachedProjects.find(p => Number(p.id) === Number(projectId));
            if (!project) return;

            const currentUser = Auth.getCurrentUser();
            document.getElementById('modal-members-title').textContent = project.title;
            document.getElementById('modal-members-sub').textContent = `Loading team members from database...`;

            const container = document.getElementById('team-members-list');
            container.innerHTML = '<div style="padding: 1.5rem; text-align: center; color: var(--text-muted);">Loading members...</div>';
            this.openModal('modal-team-members');

            try {
                const members = await API.getProjectMembers(projectId);
                document.getElementById('modal-members-sub').textContent = `Team Roster: ${members.length} of ${project.teamSize} members (${project.status})`;
                container.innerHTML = '';

                members.forEach(member => {
                    const isLeader = Number(member.id) === Number(project.creatorId);
                    const isSelf = currentUser && Number(member.id) === Number(currentUser.id);
                    const initials = (member.name || 'Member').split(' ').map(n => n[0]).join('').substring(0, 2).toUpperCase();

                    const item = document.createElement('div');
                    item.className = 'member-card';
                    item.innerHTML = `
                        <div class="member-avatar" style="${isSelf ? 'background: #059669;' : ''}">${initials}</div>
                        <div class="member-info">
                            <div class="member-name-row">
                                <span class="member-name">
                                    ${this.escapeHtml(member.name)}
                                    ${isSelf ? '<span class="chip chip-valid" style="margin-left:6px;font-size:10px;padding:1px 6px;">You</span>' : ''}
                                </span>
                                <span class="role-badge ${isLeader ? 'role-leader' : 'role-member'}">
                                    ${isLeader ? '👑 Project Creator' : isSelf ? '✓ Accepted Collaborator' : 'Collaborator'}
                                </span>
                            </div>
                            <div class="member-meta">${this.escapeHtml(member.department || 'Student')} • ${this.escapeHtml(member.year || '3rd Year')}</div>
                            <div class="member-skills">${this.escapeHtml(member.skills || 'No skills listed')}</div>
                        </div>
                    `;
                    container.appendChild(item);
                });
            } catch (err) {
                container.innerHTML = `<div style="padding: 1rem; color: #DC2626;">Failed to load roster: ${this.escapeHtml(err.message)}</div>`;
            }
        },

        escapeHtml(str) {
            if (!str) return '';
            return String(str)
                .replace(/&/g, '&amp;')
                .replace(/</g, '&lt;')
                .replace(/>/g, '&gt;')
                .replace(/"/g, '&quot;')
                .replace(/'/g, '&#039;');
        }
    };

    // Initialize application when DOM is ready
    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', () => UI.init());
    } else {
        UI.init();
    }
})();
