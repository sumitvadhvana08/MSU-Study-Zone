import React, { useState, useEffect, useMemo } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { request, downloadFile, viewFile } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import Alert from '../../components/Alert';
import { EyeIcon, DownloadIcon, SearchIcon } from '../../components/Icons';

const TIERS = [
  { id: 'FACULTY_MATERIAL', label: 'Faculty Material' },
  { id: 'SENIOR_NOTES', label: 'Senior Notes' },
  { id: 'PREVIOUS_YEAR_PAPERS', label: 'Previous Year Papers' },
];

const CATEGORY_TABS = [{ id: 'ALL', label: 'All materials' }, ...TIERS];

function getInitialCategory(searchParams) {
  const raw = searchParams.get('category') || searchParams.get('type') || '';
  if (TIERS.some((t) => t.id === raw)) return raw;
  return 'ALL';
}

function getFileTag(fileName) {
  const lower = (fileName || '').toLowerCase();
  if (lower.endsWith('.pdf')) return <span className="tag tag-pdf">PDF</span>;
  if (lower.endsWith('.pptx')) return <span className="tag tag-ppt">PPTX</span>;
  if (lower.endsWith('.ppt')) return <span className="tag tag-ppt">PPT</span>;
  return <span className="tag">File</span>;
}

export default function StudyMaterials() {
  const { user } = useAuth();
  const [searchParams, setSearchParams] = useSearchParams();
  const initialSubjectId = searchParams.get('subjectId') || '';

  const [allMaterials, setAllMaterials] = useState([]);
  const [subjects, setSubjects] = useState([]);
  const [selectedSubjectId, setSelectedSubjectId] = useState(initialSubjectId);
  const [activeCategory, setActiveCategory] = useState(() => getInitialCategory(searchParams));
  const [searchQuery, setSearchQuery] = useState('');
  const [debouncedSearch, setDebouncedSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [downloadingId, setDownloadingId] = useState(null);
  const [viewingId, setViewingId] = useState(null);

  useEffect(() => {
    setActiveCategory(getInitialCategory(searchParams));
  }, [searchParams]);

  useEffect(() => {
    if (user?.branchId && user?.semesterId) {
      loadSubjects(user.branchId, user.semesterId);
    } else {
      setSubjects([]);
    }
  }, [user?.branchId, user?.semesterId]);

  useEffect(() => {
    const timer = setTimeout(() => setDebouncedSearch(searchQuery), 300);
    return () => clearTimeout(timer);
  }, [searchQuery]);

  useEffect(() => {
    loadMaterials();
  }, [selectedSubjectId, debouncedSearch]);

  async function loadSubjects(branchId, semesterId) {
    try {
      const res = await request(`/api/public/subjects?branchId=${branchId}&semesterId=${semesterId}`);
      if (res && Array.isArray(res.data)) {
        setSubjects(res.data);
      }
    } catch (err) {
      setError(err.message || 'Failed to load enrolled subjects.');
    }
  }

  async function loadMaterials() {
    try {
      setLoading(true);
      setError('');
      let url = '/api/student/materials?';
      if (selectedSubjectId) url += `subjectId=${selectedSubjectId}&`;
      if (debouncedSearch) url += `search=${encodeURIComponent(debouncedSearch)}&`;

      const res = await request(url);
      if (res && Array.isArray(res.data)) {
        setAllMaterials(res.data);
      }
    } catch (err) {
      setError(err.message || 'Failed to load study materials.');
    } finally {
      setLoading(false);
    }
  }

  function handleCategoryChange(catId) {
    setActiveCategory(catId);
    const next = new URLSearchParams(searchParams);
    next.delete('type');
    if (catId === 'ALL') {
      next.delete('category');
    } else {
      next.set('category', catId);
    }
    setSearchParams(next, { replace: true });
  }

  async function handleDownload(material) {
    try {
      setDownloadingId(material.id);
      await downloadFile(`/api/student/materials/${material.id}/download`, material.fileName);
    } catch (err) {
      setError(`Download failed: ${err.message}`);
    } finally {
      setDownloadingId(null);
    }
  }

  async function handleView(material) {
    try {
      setViewingId(material.id);
      await viewFile(`/api/student/materials/${material.id}/view`);
    } catch (err) {
      setError(`Unable to open preview: ${err.message}`);
    } finally {
      setViewingId(null);
    }
  }

  const categoryCounts = useMemo(() => {
    return allMaterials.reduce((acc, m) => {
      const cat = m.materialType || 'FACULTY_MATERIAL';
      acc[cat] = (acc[cat] || 0) + 1;
      return acc;
    }, {});
  }, [allMaterials]);

  const filteredMaterials = useMemo(() => {
    if (activeCategory === 'ALL') return allMaterials;
    return allMaterials.filter((m) => (m.materialType || 'FACULTY_MATERIAL') === activeCategory);
  }, [allMaterials, activeCategory]);

  const groupedBySubject = useMemo(() => {
    const map = new Map();
    for (const mat of filteredMaterials) {
      const key = mat.subjectId;
      if (!map.has(key)) {
        map.set(key, {
          subjectId: mat.subjectId,
          subjectCode: mat.subjectCode,
          subjectName: mat.subjectName,
          tiers: {
            FACULTY_MATERIAL: [],
            SENIOR_NOTES: [],
            PREVIOUS_YEAR_PAPERS: [],
          },
          items: [],
        });
      }
      const group = map.get(key);
      const tierKey = TIERS.some((t) => t.id === mat.materialType)
        ? mat.materialType
        : 'FACULTY_MATERIAL';
      group.tiers[tierKey].push(mat);
      group.items.push(mat);
    }
    return Array.from(map.values()).sort((a, b) =>
      (a.subjectCode || '').localeCompare(b.subjectCode || '')
    );
  }, [filteredMaterials]);

  function renderMaterialCard(mat) {
    return (
      <article key={mat.id} className="material-card">
        <div className="material-card-body">
          <div className="material-card-head">
            {getFileTag(mat.fileName)}
            <span className="subtle-text tabular">
              {(mat.fileSize / (1024 * 1024)).toFixed(2)} MB
            </span>
          </div>
          <h3 className="material-card-title">{mat.title}</h3>
          {mat.description && <p className="material-card-desc">{mat.description}</p>}
          <div className="material-card-meta">
            <span>{mat.fileName}</span>
            {mat.uploadedAt && (
              <span className="tabular">{new Date(mat.uploadedAt).toLocaleDateString()}</span>
            )}
          </div>
        </div>

        <div className="material-card-actions">
          <button
            type="button"
            onClick={() => handleView(mat)}
            disabled={viewingId === mat.id}
            className="btn btn-secondary btn-sm"
          >
            <EyeIcon size={15} />
            <span>{viewingId === mat.id ? 'Opening...' : 'View'}</span>
          </button>
          <button
            type="button"
            onClick={() => handleDownload(mat)}
            disabled={downloadingId === mat.id}
            className="btn btn-primary btn-sm"
          >
            <DownloadIcon size={15} />
            <span>{downloadingId === mat.id ? 'Downloading...' : 'Download'}</span>
          </button>
        </div>
      </article>
    );
  }

  return (
    <div>
      <header className="page-header">
        <div>
          <h1 className="page-title">Study Library</h1>
          <p className="page-subtitle">
            Browse faculty material, senior notes, and previous year papers grouped by subject for your semester.
          </p>
        </div>
      </header>

      {(!user?.branchId || !user?.semesterId) && (
        <div className="alert alert-warning" role="status">
          <span>Select your branch and semester to browse study materials.</span>
          <Link to="/student/profile" className="btn btn-secondary btn-sm">
            Complete profile
          </Link>
        </div>
      )}

      <Alert type="danger" message={error} onClose={() => setError('')} />

      <div className="filter-bar">
        <div className="form-group">
          <label htmlFor="mat-search" className="form-label">
            Search
          </label>
          <div className="search-field">
            <span className="search-field-icon">
              <SearchIcon size={15} />
            </span>
            <input
              id="mat-search"
              type="search"
              className="form-control"
              placeholder="Title or topic"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
            />
          </div>
        </div>

        <div className="form-group">
          <label htmlFor="mat-subject-filter" className="form-label">
            Subject
          </label>
          <select
            id="mat-subject-filter"
            className="form-control"
            value={selectedSubjectId}
            onChange={(e) => setSelectedSubjectId(e.target.value)}
          >
            <option value="">All enrolled subjects</option>
            {subjects.map((sub) => (
              <option key={sub.id} value={sub.id}>
                {sub.code} — {sub.name}
              </option>
            ))}
          </select>
        </div>
      </div>

      <div className="tab-bar" role="tablist" aria-label="Material types">
        {CATEGORY_TABS.map((tab) => {
          const isActive = activeCategory === tab.id;
          const count = tab.id === 'ALL' ? allMaterials.length : categoryCounts[tab.id] || 0;
          return (
            <button
              key={tab.id}
              type="button"
              role="tab"
              aria-selected={isActive}
              className={`tab-btn${isActive ? ' active' : ''}`}
              onClick={() => handleCategoryChange(tab.id)}
            >
              <span>{tab.label}</span>
              <span className="tab-count">{count}</span>
            </button>
          );
        })}
      </div>

      {loading ? (
        <div className="state-box" role="status">
          Loading study materials...
        </div>
      ) : groupedBySubject.length === 0 ? (
        <div className="state-box">
          <div className="state-title">No study materials found</div>
          <p>
            {selectedSubjectId || searchQuery || activeCategory !== 'ALL'
              ? 'Try clearing your search, subject, or material type filter.'
              : 'No files have been uploaded for your branch and semester yet.'}
          </p>
        </div>
      ) : (
        groupedBySubject.map((group) => (
          <section key={group.subjectId} className="subject-group">
            <div className="subject-group-header">
              <span className="tag tag-code">{group.subjectCode}</span>
              <h2 className="subject-group-title">{group.subjectName}</h2>
            </div>

            {activeCategory === 'ALL' ? (
              TIERS.map((tier) => {
                const items = group.tiers[tier.id];
                if (items.length === 0) return null;

                return (
                  <div key={tier.id} className="material-tier">
                    <div className="material-tier-heading">
                      <span>{tier.label}</span>
                      <span className="material-tier-count">
                        {items.length} {items.length === 1 ? 'file' : 'files'}
                      </span>
                    </div>
                    <div className="material-grid">{items.map(renderMaterialCard)}</div>
                  </div>
                );
              })
            ) : (
              <div className="material-grid">{group.items.map(renderMaterialCard)}</div>
            )}
          </section>
        ))
      )}
    </div>
  );
}
