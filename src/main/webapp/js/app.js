/**
 * SE432 University Laboratory, Equipment & Specialized Facilities Reservation System
 * Client-side UI interactions, responsive table hydration, accessible drawer,
 * and form validation helpers aligned with DESIGN.md.
 */
(function () {
    'use strict';

    var MAX_IMAGE_BYTES = 5 * 1024 * 1024; // 5 MB
    var ALLOWED_IMAGE_EXT = ['.jpg', '.jpeg', '.png', '.gif', '.webp'];

    function initNavbarToggle() {
        var toggle = document.getElementById('navbarToggle');
        var menu = document.getElementById('navbarMenu');
        var navbar = document.querySelector('.navbar');
        if (!toggle || !menu) return;

        function setOpen(isOpen) {
            menu.classList.toggle('open', isOpen);
            toggle.setAttribute('aria-expanded', isOpen ? 'true' : 'false');
        }

        setOpen(menu.classList.contains('open'));

        toggle.addEventListener('click', function (e) {
            e.stopPropagation();
            setOpen(!menu.classList.contains('open'));
        });

        document.addEventListener('keydown', function (e) {
            if (e.key === 'Escape' && menu.classList.contains('open')) {
                setOpen(false);
                toggle.focus();
            }
        });

        document.addEventListener('click', function (e) {
            if (!menu.classList.contains('open')) return;
            if (navbar && !navbar.contains(e.target)) {
                setOpen(false);
            }
        });

        window.addEventListener('resize', function () {
            if (window.innerWidth >= 1024 && menu.classList.contains('open')) {
                setOpen(false);
            }
        });
    }

    /**
     * Automatically hydrates td[data-label] from each table's thead th labels
     * so every data table inside .table-scroll transforms cleanly into stacked
     * Swiss record cards on viewports < 768px.
     */
    function initResponsiveTables() {
        var tables = document.querySelectorAll('.table-scroll table, table.responsive-table');
        tables.forEach(function (table) {
            var headerCells = table.querySelectorAll('thead tr th');
            if (!headerCells.length) return;

            var headers = Array.prototype.map.call(headerCells, function (th) {
                return (th.textContent || '').replace(/\s+/g, ' ').trim();
            });

            table.classList.add('responsive-table');

            var rows = table.querySelectorAll('tbody tr');
            rows.forEach(function (row) {
                var cells = row.querySelectorAll('td');
                cells.forEach(function (td, idx) {
                    if (td.hasAttribute('colspan')) return;
                    if (!td.hasAttribute('data-label') && headers[idx]) {
                        td.setAttribute('data-label', headers[idx]);
                    }
                });
            });
        });
    }

    function initResourceTypeToggle() {
        var select = document.getElementById('resourceTypeSelect');
        if (!select) return;

        var sections = document.querySelectorAll('[data-type-section]');

        function updateSections() {
            var selected = select.value;
            sections.forEach(function (sec) {
                var match = sec.getAttribute('data-type-section') === selected;
                sec.classList.toggle('hidden', !match);
                var inputs = sec.querySelectorAll('input, select, textarea');
                inputs.forEach(function (inp) {
                    inp.disabled = !match;
                });
            });
        }

        select.addEventListener('change', updateSections);
        updateSections();
    }

    function initImageValidation() {
        var fileInputs = document.querySelectorAll('input[type="file"][data-image-upload]');
        fileInputs.forEach(function (input) {
            var errorEl = document.getElementById(input.getAttribute('data-error-target') || 'imageError');
            var previewEl = document.getElementById(input.getAttribute('data-preview-target') || 'imagePreview');

            input.addEventListener('change', function () {
                if (errorEl) {
                    errorEl.textContent = '';
                    errorEl.classList.add('hidden');
                }
                var file = input.files && input.files[0];
                if (!file) {
                    if (previewEl) previewEl.classList.add('hidden');
                    return;
                }

                var lowerName = file.name.toLowerCase();
                var extOk = ALLOWED_IMAGE_EXT.some(function (ext) {
                    return lowerName.endsWith(ext);
                });

                if (!extOk || (file.type && file.type.indexOf('image/') !== 0)) {
                    showFileError('Invalid file format. Allowed formats: JPG, JPEG, PNG, GIF, WEBP.');
                    input.value = '';
                    return;
                }

                if (file.size > MAX_IMAGE_BYTES) {
                    var mb = (file.size / (1024 * 1024)).toFixed(2);
                    showFileError('Image size (' + mb + ' MB) exceeds the 5 MB maximum limit.');
                    input.value = '';
                    return;
                }

                if (previewEl) {
                    var reader = new FileReader();
                    reader.onload = function (e) {
                        previewEl.src = e.target.result;
                        previewEl.classList.remove('hidden');
                    };
                    reader.readAsDataURL(file);
                }
            });

            function showFileError(msg) {
                if (errorEl) {
                    errorEl.textContent = msg;
                    errorEl.classList.remove('hidden');
                } else {
                    alert(msg);
                }
                if (previewEl) previewEl.classList.add('hidden');
            }
        });
    }

    function initTimeRangeValidation() {
        var forms = document.querySelectorAll('form[data-validate-time]');
        forms.forEach(function (form) {
            var startInput = form.querySelector('input[name="startTime"]');
            var endInput = form.querySelector('input[name="endTime"]');
            var msgEl = form.querySelector('[data-time-error]');
            if (!startInput || !endInput) return;

            function checkRange() {
                if (msgEl) {
                    msgEl.textContent = '';
                    msgEl.classList.add('hidden');
                }
                if (!startInput.value || !endInput.value) return true;
                if (startInput.value >= endInput.value) {
                    if (msgEl) {
                        msgEl.textContent = 'End time must be strictly after start time.';
                        msgEl.classList.remove('hidden');
                    }
                    return false;
                }
                return true;
            }

            startInput.addEventListener('change', checkRange);
            endInput.addEventListener('change', checkRange);
            form.addEventListener('submit', function (e) {
                if (!checkRange()) {
                    e.preventDefault();
                    endInput.focus();
                }
            });
        });
    }

    function initFacultyDepartmentFilter() {
        var facultySelects = document.querySelectorAll('select[data-dept-target]');
        facultySelects.forEach(function (facSelect) {
            var targetId = facSelect.getAttribute('data-dept-target');
            var deptSelect = document.getElementById(targetId);
            if (!deptSelect) return;

            var allOptions = Array.prototype.slice.call(deptSelect.querySelectorAll('option'));

            function filterDepartments() {
                var selectedFaculty = facSelect.value;
                var currentDept = deptSelect.value;
                var stillVisible = false;

                allOptions.forEach(function (opt) {
                    var optFaculty = opt.getAttribute('data-faculty');
                    if (!optFaculty || !selectedFaculty || optFaculty === selectedFaculty) {
                        opt.hidden = false;
                        opt.disabled = false;
                        if (opt.value === currentDept) stillVisible = true;
                    } else {
                        opt.hidden = true;
                        opt.disabled = true;
                    }
                });

                if (currentDept && !stillVisible) {
                    deptSelect.value = '';
                }
            }

            facSelect.addEventListener('change', filterDepartments);
            filterDepartments();
        });
    }

    function initRejectToggles() {
        var triggers = document.querySelectorAll('[data-reject-toggle]');
        triggers.forEach(function (btn) {
            btn.addEventListener('click', function () {
                var targetId = btn.getAttribute('data-reject-toggle');
                var box = document.getElementById(targetId);
                if (!box) return;
                var willOpen = box.classList.contains('hidden');
                box.classList.toggle('hidden');
                btn.setAttribute('aria-expanded', willOpen ? 'true' : 'false');
                if (willOpen) {
                    var input = box.querySelector('input[name="reason"], textarea[name="reason"]');
                    if (input) input.focus();
                }
            });
        });
    }

    function initHistoryToggles() {
        var triggers = document.querySelectorAll('[data-history-toggle]');
        triggers.forEach(function (btn) {
            btn.addEventListener('click', function () {
                var targetId = btn.getAttribute('data-history-toggle');
                var box = document.getElementById(targetId);
                if (!box) return;
                var willOpen = box.classList.contains('hidden');
                box.classList.toggle('hidden');
                btn.setAttribute('aria-expanded', willOpen ? 'true' : 'false');
            });
        });
    }

    function initTabs() {
        var navs = document.querySelectorAll('[data-tabs]');
        navs.forEach(function (nav) {
            var buttons = nav.querySelectorAll('.tab-btn');
            var panels = document.querySelectorAll('.tab-panel[data-tab-panel]');
            if (!buttons.length) return;

            function activate(tabKey) {
                buttons.forEach(function (b) {
                    var isActive = b.getAttribute('data-tab') === tabKey;
                    b.classList.toggle('active', isActive);
                    b.setAttribute('aria-selected', isActive ? 'true' : 'false');
                });
                panels.forEach(function (p) {
                    p.classList.toggle('active', p.getAttribute('data-tab-panel') === tabKey);
                });
            }

            buttons.forEach(function (btn) {
                btn.addEventListener('click', function () {
                    var key = btn.getAttribute('data-tab');
                    activate(key);
                    if (window.history && window.history.replaceState) {
                        window.history.replaceState(null, '', '#' + key);
                    }
                });
            });

            var initial = window.location.hash ? window.location.hash.substring(1) : '';
            var validInitial = Array.prototype.some.call(buttons, function (b) {
                return b.getAttribute('data-tab') === initial;
            });
            activate(validInitial ? initial : buttons[0].getAttribute('data-tab'));
        });
    }

    function initPasswordMatch() {
        var form = document.querySelector('form[data-validate-password]');
        if (!form) return;
        var pw = form.querySelector('input[name="password"]');
        var confirmPw = form.querySelector('input[name="confirmPassword"]');
        var err = form.querySelector('[data-password-error]');
        if (!pw || !confirmPw) return;

        form.addEventListener('submit', function (e) {
            if (err) {
                err.textContent = '';
                err.classList.add('hidden');
            }
            if (pw.value.length < 6) {
                e.preventDefault();
                if (err) {
                    err.textContent = 'Password must be at least 6 characters long.';
                    err.classList.remove('hidden');
                }
                pw.focus();
                return;
            }
            if (pw.value !== confirmPw.value) {
                e.preventDefault();
                if (err) {
                    err.textContent = 'Passwords do not match.';
                    err.classList.remove('hidden');
                }
                confirmPw.focus();
            }
        });
    }

    window.fillDemoAccount = function (email, password) {
        var emailEl = document.getElementById('loginEmail');
        var pwEl = document.getElementById('loginPassword');
        if (emailEl) emailEl.value = email;
        if (pwEl) pwEl.value = password;
    };

    function initSubmitFeedback() {
        var forms = document.querySelectorAll('form');
        forms.forEach(function (form) {
            form.addEventListener('submit', function (e) {
                if (e.defaultPrevented) return;
                var submitter = e.submitter || form.querySelector('button[type="submit"], input[type="submit"]');
                if (submitter && submitter.tagName === 'BUTTON') {
                    submitter.classList.add('is-loading');
                }
            });
        });
        window.addEventListener('pageshow', function () {
            document.querySelectorAll('.is-loading').forEach(function (el) {
                el.classList.remove('is-loading');
            });
        });
    }

    document.addEventListener('DOMContentLoaded', function () {
        initNavbarToggle();
        initResponsiveTables();
        initResourceTypeToggle();
        initImageValidation();
        initTimeRangeValidation();
        initFacultyDepartmentFilter();
        initRejectToggles();
        initHistoryToggles();
        initTabs();
        initPasswordMatch();
        initSubmitFeedback();
    });
})();
